package com.loanengine.application.service;

import com.loanengine.application.scoring.CreditScoreResult;
import com.loanengine.application.scoring.service.CreditScoringService;

import com.loanengine.application.eligibility.model.EligibilityResult;
import com.loanengine.application.eligibility.rules.EligibilityRuleEvaluator;

import com.loanengine.application.eligibility.dto.EligibilityDecisionHistoryItem;
import com.loanengine.application.eligibility.dto.EligibilityDecisionHistoryResponse;

import com.loanengine.application.entity.CreditProfile;
import com.loanengine.application.entity.EligibilityDecisionEntity;
import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;

import com.loanengine.application.exception.ResourceNotFoundException;
import com.loanengine.application.repository.LoanApplicationRepository;
import com.loanengine.application.repository.EligibilityDecisionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LoanEligibilityService {

    private final LoanApplicationRepository loanApplicationRepository;
    private final CreditProfileService creditProfileService;
    private final CreditScoringService creditScoringService;
    private final EligibilityRuleEvaluator eligibilityRuleEvaluator;
    private final EligibilityDecisionRepository eligibilityDecisionRepository;

    public LoanEligibilityService(
            LoanApplicationRepository loanApplicationRepository,
            CreditProfileService creditProfileService,
            CreditScoringService creditScoringService,
            EligibilityRuleEvaluator eligibilityRuleEvaluator,
            EligibilityDecisionRepository eligibilityDecisionRepository) {

        this.loanApplicationRepository = loanApplicationRepository;
        this.creditProfileService = creditProfileService;
        this.creditScoringService = creditScoringService;
        this.eligibilityRuleEvaluator = eligibilityRuleEvaluator;
        this.eligibilityDecisionRepository = eligibilityDecisionRepository;
    }

    /**
     * Evaluates loan eligibility and persists the resulting decision.
     *
     * Every successful evaluation creates a new history record.
     * Loan application status is not changed by this method.
     */
    @Transactional
    public EligibilityResult evaluateLoanEligibility(
            Long loanApplicationId) {

        // Validate loan application ID.
        if (loanApplicationId == null || loanApplicationId <= 0) {
            throw new IllegalArgumentException(
                    "A valid loan application ID is required."
            );
        }

        // Step 1: Retrieve loan application.
        LoanApplication loanApplication =
                loanApplicationRepository.findById(loanApplicationId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Loan application not found with ID: "
                                        + loanApplicationId
                        ));

        // Step 2: Validate application status.
        LoanStatus status = loanApplication.getStatus();

        if (status != LoanStatus.PENDING
                && status != LoanStatus.UNDER_REVIEW) {

            throw new IllegalStateException(
                    "Loan application cannot be evaluated because its status is: "
                            + status
            );
        }

        // Step 3: Retrieve customer ID.
        Long customerId = loanApplication.getCustomer().getId();

        // Step 4: Retrieve latest credit profile.
        CreditProfile creditProfile =
                creditProfileService.getLatestCreditProfile(customerId);

        // Step 5: Calculate credit score when sufficient payment history exists.
        CreditScoreResult creditScoreResult = null;

        if (hasSufficientPaymentHistory(creditProfile)) {

            creditScoreResult =
                    creditScoringService.calculateCreditScore(
                            creditProfile
                    );
        }

        // Step 6: Evaluate eligibility.
        EligibilityResult eligibilityResult =
                eligibilityRuleEvaluator.evaluate(
                        loanApplication,
                        creditProfile,
                        creditScoreResult
                );

        // Step 7: Persist decision.
        EligibilityDecisionEntity decisionEntity =
                new EligibilityDecisionEntity(
                        loanApplication,
                        creditProfile,
                        eligibilityResult.decision(),
                        eligibilityResult.reasons(),
                        eligibilityResult.debtToIncomeRatio(),
                        eligibilityResult.creditScore(),
                        eligibilityResult.creditRiskCategory(),
                        eligibilityResult.ruleVersion()
                );

        eligibilityDecisionRepository.save(decisionEntity);

        // Step 8: Return evaluation result.
        return eligibilityResult;
    }

    /**
     * Retrieves all historical eligibility decisions
     * for a loan application, newest first.
     */
    @Transactional(readOnly = true)
    public EligibilityDecisionHistoryResponse
    getEligibilityDecisionHistory(Long loanApplicationId) {

        // Step 1: Validate ID.
        if (loanApplicationId == null || loanApplicationId <= 0) {
            throw new IllegalArgumentException(
                    "A valid loan application ID is required."
            );
        }

        // Step 2: Verify loan application exists.
        loanApplicationRepository.findById(loanApplicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loan application not found with ID: "
                                + loanApplicationId
                ));

        // Step 3: Retrieve historical decisions.
        List<EligibilityDecisionEntity> decisions =
                eligibilityDecisionRepository
                        .findByLoanApplication_IdOrderByEvaluatedAtDesc(
                                loanApplicationId
                        );

        // Step 4: Convert entities to DTOs.
        List<EligibilityDecisionHistoryItem> history =
                decisions.stream()
                        .map(decision -> new EligibilityDecisionHistoryItem(
                                decision.getId(),
                                decision.getDecision(),
                                decision.getReasons(),
                                decision.getDebtToIncomeRatio(),
                                decision.getCreditScore(),
                                decision.getCreditRiskCategory(),
                                decision.getRuleVersion(),
                                decision.getEvaluatedAt()
                        ))
                        .toList();

        // Step 5: Return response.
        return new EligibilityDecisionHistoryResponse(
                loanApplicationId,
                history
        );
    }

    /**
     * Checks whether sufficient payment history exists
     * for credit score calculation.
     */
    private boolean hasSufficientPaymentHistory(
            CreditProfile profile) {

        if (profile == null) {
            return false;
        }

        Integer totalPayments =
                profile.getTotalPaymentsLast12Months();

        Integer onTimePayments =
                profile.getOnTimePaymentsLast12Months();

        return totalPayments != null
                && totalPayments > 0
                && onTimePayments != null
                && onTimePayments >= 0
                && onTimePayments <= totalPayments;
    }
}