package com.loanengine.application.service;

import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class LoanApplicationStatusWorkflow {

    private static final Map<LoanStatus, Set<LoanStatus>> ALLOWED_TRANSITIONS =
            Map.of(
                    LoanStatus.PENDING,
                    Set.of(LoanStatus.CANCELLED),

                    LoanStatus.UNDER_REVIEW,
                    Set.of(LoanStatus.CANCELLED),

                    LoanStatus.APPROVED,
                    Set.of(),

                    LoanStatus.REJECTED,
                    Set.of(),

                    LoanStatus.CANCELLED,
                    Set.of()
            );

    /**
     * Validates transitions requested through the manual status API.
     *
     * Review-related transitions are handled by LoanReviewService so
     * they always include reviewer attribution and audit notes. Final
     * automated eligibility decisions remain engine-owned.
     */
    public void validateTransition(
            LoanStatus currentStatus,
            LoanStatus newStatus) {

        if (currentStatus == null || newStatus == null) {
            throw new InvalidLoanStatusTransitionException(
                    "Current status and new status must not be null"
            );
        }

        Set<LoanStatus> allowedStatuses =
                ALLOWED_TRANSITIONS.get(currentStatus);

        if (allowedStatuses == null
                || !allowedStatuses.contains(newStatus)) {

            throw new InvalidLoanStatusTransitionException(
                    "Status transition from "
                            + currentStatus
                            + " to "
                            + newStatus
                            + " is not allowed"
            );
        }
    }

    /**
     * Validates transitions performed by the eligibility engine.
     *
     * Eligibility decisions are allowed to approve or reject
     * applications. Manual API transitions cannot do this.
     */
    public void validateEligibilityDecisionTransition(
            LoanStatus currentStatus,
            LoanStatus newStatus) {

        if (currentStatus == null || newStatus == null) {
            throw new InvalidLoanStatusTransitionException(
                    "Current status and new status must not be null"
            );
        }

        boolean applicationCanBeEvaluated =
                currentStatus == LoanStatus.PENDING
                        || currentStatus == LoanStatus.UNDER_REVIEW;

        boolean validDecisionStatus =
                newStatus == LoanStatus.APPROVED
                        || newStatus == LoanStatus.REJECTED
                        || newStatus == LoanStatus.UNDER_REVIEW;

        if (!applicationCanBeEvaluated || !validDecisionStatus) {
            throw new InvalidLoanStatusTransitionException(
                    "Eligibility decision cannot transition loan status from "
                            + currentStatus
                            + " to "
                            + newStatus
            );
        }
    }
}