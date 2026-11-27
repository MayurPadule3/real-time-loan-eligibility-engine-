package com.loanengine.application.service;

import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoanApplicationStatusWorkflowTest {

    private final LoanApplicationStatusWorkflow workflow =
            new LoanApplicationStatusWorkflow();

    @Test
    void shouldAllowPendingToUnderReview() {
        assertDoesNotThrow(() ->
                workflow.validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.UNDER_REVIEW
                )
        );
    }

    @Test
    void shouldAllowPendingToCancelled() {
        assertDoesNotThrow(() ->
                workflow.validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.CANCELLED
                )
        );
    }

    @Test
    void shouldAllowUnderReviewToCancelled() {
        assertDoesNotThrow(() ->
                workflow.validateTransition(
                        LoanStatus.UNDER_REVIEW,
                        LoanStatus.CANCELLED
                )
        );
    }

    @Test
    void shouldRejectPendingToApproved() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.APPROVED
                )
        );
    }

    @Test
    void shouldRejectPendingToRejected() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.REJECTED
                )
        );
    }

    @Test
    void shouldRejectUnderReviewToApproved() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.UNDER_REVIEW,
                        LoanStatus.APPROVED
                )
        );
    }

    @Test
    void shouldRejectUnderReviewToRejected() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.UNDER_REVIEW,
                        LoanStatus.REJECTED
                )
        );
    }

    @Test
    void shouldRejectCancelledToAnyOtherStatus() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.CANCELLED,
                        LoanStatus.PENDING
                )
        );
    }

    @Test
    void shouldRejectApprovedToAnyOtherStatus() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.APPROVED,
                        LoanStatus.CANCELLED
                )
        );
    }

    @Test
    void shouldRejectRejectedToAnyOtherStatus() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.REJECTED,
                        LoanStatus.PENDING
                )
        );
    }

    @Test
    void shouldRejectSameStatusTransition() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.PENDING
                )
        );
    }

    @Test
    void shouldRejectNullCurrentStatus() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        null,
                        LoanStatus.UNDER_REVIEW
                )
        );
    }

    @Test
    void shouldRejectNullNewStatus() {
        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> workflow.validateTransition(
                        LoanStatus.PENDING,
                        null
                )
        );
    }
}