package com.loanengine.application.dto;

import com.loanengine.application.entity.LoanStatus;

import jakarta.validation.constraints.NotNull;

public class LoanApplicationStatusUpdateRequest {

    @NotNull(message = "Status is required")
    private LoanStatus status;

    public LoanApplicationStatusUpdateRequest() {
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }
}