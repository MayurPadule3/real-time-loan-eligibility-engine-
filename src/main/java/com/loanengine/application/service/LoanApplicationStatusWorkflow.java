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
                    Set.of(
                            LoanStatus.UNDER_REVIEW,
                            LoanStatus.CANCELLED
                    ),

                    LoanStatus.UNDER_REVIEW,
                    Set.of(
                            LoanStatus.CANCELLED
                    ),

                    LoanStatus.APPROVED,
                    Set.of(),

                    LoanStatus.REJECTED,
                    Set.of(),

                    LoanStatus.CANCELLED,
                    Set.of()
            );

    public void validateTransition(
            LoanStatus currentStatus,
            LoanStatus newStatus
    ) {

        if (currentStatus == null || newStatus == null) {
            throw new InvalidLoanStatusTransitionException(
                    "Current status and new status must not be null"
            );
        }

        Set<LoanStatus> allowedStatuses =
                ALLOWED_TRANSITIONS.get(currentStatus);

        if (allowedStatuses == null || !allowedStatuses.contains(newStatus)) {

            throw new InvalidLoanStatusTransitionException(
                    "Status transition from "
                            + currentStatus
                            + " to "
                            + newStatus
                            + " is not allowed"
            );
        }
    }
}