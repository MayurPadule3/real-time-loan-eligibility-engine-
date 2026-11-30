package com.loanengine.application.service;

import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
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
import com.loanengine.application.review.entity.LoanReviewAction;
import com.loanengine.application.review.repository.LoanApplicationReviewRepository;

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
    private final LoanApplicationStatusWorkflow statusWorkflow;
    private final LoanApplicationReviewRepository loanApplicationReviewRepository;

    public LoanEligibilityService(
            LoanApplicationRepository loanApplicationRepository,
            CreditProfileService creditProfileService,
            CreditScoringService creditScoringService,
            EligibilityRuleEvaluator eligibilityRuleEvaluator,
            EligibilityDecisionRepository eligibilityDecisionRepository,
            LoanApplicationStatusWorkflow statusWorkflow,
            LoanApplicationReviewRepository loanApplicationReviewRepository) {

        this.loanApplicationRepository = loanApplicationRepository;
        this.creditProfileService = creditProfileService;
        this.creditScoringService = creditScoringService;
        this.eligibilityRuleEvaluator = eligibilityRuleEvaluator;
        this.eligibilityDecisionRepository = eligibilityDecisionRepository;
        this.statusWorkflow = statusWorkflow;
        this.loanApplicationReviewRepository = loanApplicationReviewRepository;
    }

    /**
     * Evaluates loan eligibility, persists the decision,
     * and updates the loan application status.
     *
     * Each successful evaluation creates a decision-history record.
     *
     * The decision persistence and loan-status update happen
     * within the same transaction.
     */
    @Transactional
    public EligibilityResult evaluateLoanEligibility(
            Long loanApplicationId) {

        // Step 1: Validate loan application ID.
        if (loanApplicationId == null || loanApplicationId <= 0) {
            throw new IllegalArgumentException(
                    "A valid loan application ID is required."
            );
        }

        // Step 2: Retrieve loan application.
        LoanApplication loanApplication =
                loanApplicationRepository.findById(loanApplicationId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Loan application not found with ID: "
                                        + loanApplicationId
                        ));

        // Step 3: Validate application status.
        LoanStatus currentStatus = loanApplication.getStatus();

        // Once an officer explicitly starts a human review, the automated
        // eligibility engine must not finalize that application. The officer
        // must complete the decision through the audited review workflow.
        if (currentStatus == LoanStatus.UNDER_REVIEW
                && loanApplicationReviewRepository.existsByLoanApplicationIdAndAction(
                        loanApplicationId, LoanReviewAction.START_REVIEW)) {
            throw new InvalidLoanStatusTransitionException(
                    "Loan application is in human review and cannot be finalized by the automated eligibility engine."
            );
        }

        if (currentStatus != LoanStatus.PENDING
                && currentStatus != LoanStatus.UNDER_REVIEW) {

            throw new InvalidLoanStatusTransitionException(
                    "Loan application cannot be evaluated because its status is: "
                            + currentStatus
            );
        }

        // Step 4: Retrieve customer ID.
        Long customerId = loanApplication.getCustomer().getId();

        // Step 5: Retrieve latest credit profile.
        CreditProfile creditProfile =
                creditProfileService.getLatestCreditProfile(customerId);

        // Step 6: Calculate credit score when sufficient
        // payment history exists.
        CreditScoreResult creditScoreResult = null;

        if (hasSufficientPaymentHistory(creditProfile)) {

            creditScoreResult =
                    creditScoringService.calculateCreditScore(
                            creditProfile
                    );
        }

        // Step 7: Evaluate eligibility.
        EligibilityResult eligibilityResult =
                eligibilityRuleEvaluator.evaluate(
                        loanApplication,
                        creditProfile,
                        creditScoreResult
                );

        // Step 8: Determine the new loan application status.
        LoanStatus newStatus =
                mapDecisionToLoanStatus(
                        eligibilityResult.decision().name()
                );

        // Step 9: Validate the eligibility-engine transition.
        statusWorkflow.validateEligibilityDecisionTransition(
                currentStatus,
                newStatus
        );

        // Step 10: Update application status if it changed.
        if (currentStatus != newStatus) {

            loanApplication.setStatus(newStatus);

            loanApplicationRepository.save(loanApplication);
        }

        // Step 11: Persist eligibility decision history.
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

        // Step 12: Return evaluation result.
        return eligibilityResult;
    }

    /**
     * Maps an eligibility decision to a loan application status.
     */
    private LoanStatus mapDecisionToLoanStatus(String decision) {

        return switch (decision) {

            case "APPROVED" ->
                    LoanStatus.APPROVED;

            case "REJECTED" ->
                    LoanStatus.REJECTED;

            case "MANUAL_REVIEW" ->
                    LoanStatus.UNDER_REVIEW;

            default ->
                    throw new IllegalStateException(
                            "Unsupported eligibility decision: "
                                    + decision
                    );
        };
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
                        .map(decision ->
                                new EligibilityDecisionHistoryItem(
                                        decision.getId(),
                                        decision.getDecision(),
                                        decision.getReasons(),
                                        decision.getDebtToIncomeRatio(),
                                        decision.getCreditScore(),
                                        decision.getCreditRiskCategory(),
                                        decision.getRuleVersion(),
                                        decision.getEvaluatedAt()
                                )
                        )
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