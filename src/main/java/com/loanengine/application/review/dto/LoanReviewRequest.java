package com.loanengine.application.review.dto;

import com.loanengine.application.review.entity.LoanReviewAction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LoanReviewRequest {
    @NotNull(message = "Review action is required")
    private LoanReviewAction action;

    @NotBlank(message = "Review notes are required")
    @Size(min = 10, max = 2000, message = "Review notes must be between 10 and 2000 characters")
    private String notes;

    public LoanReviewAction getAction() { return action; }
    public void setAction(LoanReviewAction action) { this.action = action; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
