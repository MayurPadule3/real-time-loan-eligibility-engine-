package com.loanengine.application.service;

import com.loanengine.application.entity.CreditProfile;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.EligibilityDecisionEntity;
import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
import com.loanengine.application.exception.ResourceNotFoundException;

import com.loanengine.application.repository.LoanApplicationRepository;
import com.loanengine.application.repository.EligibilityDecisionRepository;
import com.loanengine.application.review.entity.LoanReviewAction;
import com.loanengine.application.review.repository.LoanApplicationReviewRepository;

import com.loanengine.application.scoring.CreditScoreResult;
import com.loanengine.application.scoring.CreditRiskCategory;
import com.loanengine.application.scoring.service.CreditScoringService;

import com.loanengine.application.eligibility.model.EligibilityDecision;
import com.loanengine.application.eligibility.model.EligibilityReason;
import com.loanengine.application.eligibility.model.EligibilityResult;
import com.loanengine.application.eligibility.rules.EligibilityRuleEvaluator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanEligibilityServiceTest {

    @Mock
    private LoanApplicationRepository loanApplicationRepository;

    @Mock
    private CreditProfileService creditProfileService;

    @Mock
    private CreditScoringService creditScoringService;

    @Mock
    private EligibilityRuleEvaluator eligibilityRuleEvaluator;

    @Mock
    private EligibilityDecisionRepository eligibilityDecisionRepository;

    @Mock
    private LoanApplicationStatusWorkflow statusWorkflow;

    @Mock
    private LoanApplicationReviewRepository loanApplicationReviewRepository;

    @InjectMocks
    private LoanEligibilityService loanEligibilityService;

    private LoanApplication loanApplication;
    private Customer customer;
    private CreditProfile creditProfile;
    private CreditScoreResult creditScoreResult;
    private EligibilityResult eligibilityResult;

    private final Long loanApplicationId = 1L;
    private final Long customerId = 10L;

    @BeforeEach
    void setUp() {

        customer = mock(Customer.class);
        loanApplication = mock(LoanApplication.class);
        creditProfile = mock(CreditProfile.class);

        creditScoreResult = new CreditScoreResult(
                808,
                CreditRiskCategory.LOW,
                new BigDecimal("95.00"),
                new BigDecimal("90.00"),
                new BigDecimal("85.00"),
                new BigDecimal("80.00"),
                new BigDecimal("100.00"),
                "1.0"
        );

        eligibilityResult = new EligibilityResult(
                EligibilityDecision.APPROVED,
                List.of(EligibilityReason.ELIGIBLE),
                new BigDecimal("39.61"),
                808,
                CreditRiskCategory.LOW,
                "1.0"
        );
    }

    /**
     * Configures a valid loan application for eligibility evaluation.
     */
    private void configureValidLoanApplication() {

        when(loanApplication.getStatus())
                .thenReturn(LoanStatus.PENDING);

        when(loanApplication.getCustomer())
                .thenReturn(customer);

        when(customer.getId())
                .thenReturn(customerId);
    }

    /**
     * Configures valid credit profile and credit score.
     */
    private void configureValidCreditProfile() {

        when(creditProfileService.getLatestCreditProfile(customerId))
                .thenReturn(creditProfile);

        when(creditProfile.getTotalPaymentsLast12Months())
                .thenReturn(12);

        when(creditProfile.getOnTimePaymentsLast12Months())
                .thenReturn(10);

        when(creditScoringService.calculateCreditScore(creditProfile))
                .thenReturn(creditScoreResult);
    }

    @Test
    void evaluateLoanEligibilityShouldReturnResultAndPersistDecision() {

        // Arrange
        configureValidLoanApplication();

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        configureValidCreditProfile();

        when(eligibilityRuleEvaluator.evaluate(
                loanApplication,
                creditProfile,
                creditScoreResult
        )).thenReturn(eligibilityResult);

        // Act
        EligibilityResult result =
                loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                );

        // Assert returned result
        assertNotNull(result);

        assertEquals(
                EligibilityDecision.APPROVED,
                result.decision()
        );

        assertEquals(808, result.creditScore());

        assertEquals(
                CreditRiskCategory.LOW,
                result.creditRiskCategory()
        );

        // Verify existing workflow
        verify(loanApplicationRepository)
                .findById(loanApplicationId);

        verify(creditProfileService)
                .getLatestCreditProfile(customerId);

        verify(creditScoringService)
                .calculateCreditScore(creditProfile);

        verify(eligibilityRuleEvaluator)
                .evaluate(
                        loanApplication,
                        creditProfile,
                        creditScoreResult
                );

        // Verify APPROVED status update
        verify(statusWorkflow)
                .validateEligibilityDecisionTransition(
                        LoanStatus.PENDING,
                        LoanStatus.APPROVED
                );

        verify(loanApplication)
                .setStatus(LoanStatus.APPROVED);

        verify(loanApplicationRepository)
                .save(loanApplication);

        // Verify decision persistence
        ArgumentCaptor<EligibilityDecisionEntity> captor =
                ArgumentCaptor.forClass(EligibilityDecisionEntity.class);

        verify(eligibilityDecisionRepository)
                .save(captor.capture());

        EligibilityDecisionEntity savedDecision =
                captor.getValue();

        assertNotNull(savedDecision);

        assertSame(
                loanApplication,
                savedDecision.getLoanApplication()
        );

        assertSame(
                creditProfile,
                savedDecision.getCreditProfile()
        );

        assertEquals(
                EligibilityDecision.APPROVED,
                savedDecision.getDecision()
        );

        assertEquals(
                List.of(EligibilityReason.ELIGIBLE),
                savedDecision.getReasons()
        );

        assertEquals(
                new BigDecimal("39.61"),
                savedDecision.getDebtToIncomeRatio()
        );

        assertEquals(
                808,
                savedDecision.getCreditScore()
        );

        assertEquals(
                CreditRiskCategory.LOW,
                savedDecision.getCreditRiskCategory()
        );

        assertEquals(
                "1.0",
                savedDecision.getRuleVersion()
        );
    }

    @Test
    void evaluateLoanEligibilityShouldUpdateStatusToRejected() {

        // Arrange
        configureValidLoanApplication();

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        configureValidCreditProfile();

        EligibilityResult rejectedResult =
                new EligibilityResult(
                        EligibilityDecision.REJECTED,
                        List.of(
                                EligibilityReason.HIGH_DEBT_TO_INCOME_RATIO
                        ),
                        new BigDecimal("55.00"),
                        808,
                        CreditRiskCategory.HIGH,
                        "1.0"
                );

        when(eligibilityRuleEvaluator.evaluate(
                loanApplication,
                creditProfile,
                creditScoreResult
        )).thenReturn(rejectedResult);

        // Act
        EligibilityResult result =
                loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                );

        // Assert
        assertNotNull(result);

        assertEquals(
                EligibilityDecision.REJECTED,
                result.decision()
        );

        assertEquals(
                List.of(EligibilityReason.HIGH_DEBT_TO_INCOME_RATIO),
                result.reasons()
        );

        assertEquals(
                new BigDecimal("55.00"),
                result.debtToIncomeRatio()
        );

        assertEquals(
                808,
                result.creditScore()
        );

        assertEquals(
                CreditRiskCategory.HIGH,
                result.creditRiskCategory()
        );

        assertEquals(
                "1.0",
                result.ruleVersion()
        );

        // Verify workflow validation
        verify(statusWorkflow)
                .validateEligibilityDecisionTransition(
                        LoanStatus.PENDING,
                        LoanStatus.REJECTED
                );

        // Verify loan application status update
        verify(loanApplication)
                .setStatus(LoanStatus.REJECTED);

        verify(loanApplicationRepository)
                .save(loanApplication);

        // Verify eligibility decision persistence
        verify(eligibilityDecisionRepository)
                .save(any(EligibilityDecisionEntity.class));
    }

    @Test
    void evaluateLoanEligibilityShouldUpdateStatusToUnderReviewWhenManualReviewRequired() {

        // Arrange
        configureValidLoanApplication();

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        when(creditProfileService.getLatestCreditProfile(customerId))
                .thenReturn(creditProfile);

        when(creditProfile.getTotalPaymentsLast12Months())
                .thenReturn(0);

        when(creditProfile.getOnTimePaymentsLast12Months())
                .thenReturn(0);

        EligibilityResult manualReviewResult =
                new EligibilityResult(
                        EligibilityDecision.MANUAL_REVIEW,
                        List.of(
                                EligibilityReason.INSUFFICIENT_CREDIT_DATA
                        ),
                        new BigDecimal("39.61"),
                        null,
                        null,
                        "1.0"
                );

        when(eligibilityRuleEvaluator.evaluate(
                loanApplication,
                creditProfile,
                null
        )).thenReturn(manualReviewResult);

        // Act
        EligibilityResult result =
                loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                );

        // Assert result
        assertNotNull(result);

        assertEquals(
                EligibilityDecision.MANUAL_REVIEW,
                result.decision()
        );

        assertNull(result.creditScore());

        assertNull(result.creditRiskCategory());

        assertEquals(
                List.of(EligibilityReason.INSUFFICIENT_CREDIT_DATA),
                result.reasons()
        );

        // Verify credit score calculation was skipped
        verify(creditScoringService, never())
                .calculateCreditScore(any(CreditProfile.class));

        verify(eligibilityRuleEvaluator)
                .evaluate(
                        loanApplication,
                        creditProfile,
                        null
                );

        // Verify status moves to UNDER_REVIEW
        verify(statusWorkflow)
                .validateEligibilityDecisionTransition(
                        LoanStatus.PENDING,
                        LoanStatus.UNDER_REVIEW
                );

        verify(loanApplication)
                .setStatus(LoanStatus.UNDER_REVIEW);

        verify(loanApplicationRepository)
                .save(loanApplication);

        // Verify MANUAL_REVIEW decision is persisted
        ArgumentCaptor<EligibilityDecisionEntity> captor =
                ArgumentCaptor.forClass(EligibilityDecisionEntity.class);

        verify(eligibilityDecisionRepository)
                .save(captor.capture());

        EligibilityDecisionEntity savedDecision =
                captor.getValue();

        assertNotNull(savedDecision);

        assertEquals(
                EligibilityDecision.MANUAL_REVIEW,
                savedDecision.getDecision()
        );

        assertEquals(
                List.of(EligibilityReason.INSUFFICIENT_CREDIT_DATA),
                savedDecision.getReasons()
        );

        assertNull(savedDecision.getCreditScore());

        assertNull(savedDecision.getCreditRiskCategory());

        assertEquals(
                new BigDecimal("39.61"),
                savedDecision.getDebtToIncomeRatio()
        );

        assertEquals(
                "1.0",
                savedDecision.getRuleVersion()
        );
    }

    @Test
    void shouldBlockAutomatedEvaluationAfterHumanReviewHasStarted() {
        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));
        when(loanApplication.getStatus()).thenReturn(LoanStatus.UNDER_REVIEW);
        when(loanApplicationReviewRepository.existsByLoanApplicationIdAndAction(
                loanApplicationId, LoanReviewAction.START_REVIEW))
                .thenReturn(true);

        assertThrows(InvalidLoanStatusTransitionException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(loanApplicationId));

        verifyNoInteractions(creditProfileService, creditScoringService, eligibilityRuleEvaluator);
        verify(eligibilityDecisionRepository, never()).save(any());
    }

    @Test
    void evaluateLoanEligibilityShouldThrowExceptionWhenIdIsInvalid() {

        // Act and Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(0L)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(-1L)
        );

        verifyNoInteractions(
                loanApplicationRepository,
                creditProfileService,
                creditScoringService,
                eligibilityRuleEvaluator,
                eligibilityDecisionRepository,
                statusWorkflow
        );
    }

    @Test
    void evaluateLoanEligibilityShouldThrowExceptionWhenLoanApplicationDoesNotExist() {

        // Arrange
        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.empty());

        // Act and Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                )
        );

        verify(loanApplicationRepository)
                .findById(loanApplicationId);

        verifyNoInteractions(
                creditProfileService,
                creditScoringService,
                eligibilityRuleEvaluator,
                eligibilityDecisionRepository,
                statusWorkflow
        );
    }

    @Test
    void evaluateLoanEligibilityShouldThrowExceptionWhenCreditProfileDoesNotExist() {

        // Arrange
        configureValidLoanApplication();

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        when(creditProfileService.getLatestCreditProfile(customerId))
                .thenThrow(new ResourceNotFoundException(
                        "No credit profile found for customer ID: "
                                + customerId
                ));

        // Act and Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                )
        );

        verify(creditProfileService)
                .getLatestCreditProfile(customerId);

        verifyNoInteractions(
                creditScoringService,
                eligibilityRuleEvaluator,
                eligibilityDecisionRepository,
                statusWorkflow
        );
    }

    @Test
    void evaluateLoanEligibilityShouldThrowExceptionWhenApplicationStatusIsInvalid() {

        // Arrange
        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        when(loanApplication.getStatus())
                .thenReturn(LoanStatus.APPROVED);

        // Act and Assert
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                )
        );

        verifyNoInteractions(
                creditProfileService,
                creditScoringService,
                eligibilityRuleEvaluator,
                eligibilityDecisionRepository,
                statusWorkflow
        );
    }
}