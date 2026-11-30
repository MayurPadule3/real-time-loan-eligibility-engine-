package com.loanengine.application.review.dto;

import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.review.entity.LoanReviewAction;
import java.time.LocalDateTime;

public record LoanReviewResponse(
        Long reviewId,
        Long loanApplicationId,
        Long reviewerUserId,
        String reviewerEmail,
        LoanReviewAction action,
        LoanStatus previousStatus,
        LoanStatus newStatus,
        String notes,
        LocalDateTime createdAt
) {}
