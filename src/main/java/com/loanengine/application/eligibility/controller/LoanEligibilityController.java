package com.loanengine.application.eligibility.controller;

import com.loanengine.application.eligibility.model.EligibilityResult;
import com.loanengine.application.eligibility.dto.EligibilityDecisionHistoryResponse;
import com.loanengine.application.service.LoanEligibilityService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/loan-eligibility")
public class LoanEligibilityController {

    private final LoanEligibilityService loanEligibilityService;

    public LoanEligibilityController(
            LoanEligibilityService loanEligibilityService) {

        this.loanEligibilityService = loanEligibilityService;
    }

    /**
     * Evaluates loan eligibility.
     * Only LOAN_OFFICER and ADMIN can access this endpoint.
     */
    @PostMapping("/{loanApplicationId}/evaluate")
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<EligibilityResult> evaluateLoanEligibility(
            @PathVariable Long loanApplicationId) {

        EligibilityResult result =
                loanEligibilityService.evaluateLoanEligibility(
                        loanApplicationId
                );

        return ResponseEntity.ok(result);
    }

    /**
     * Retrieves eligibility decision history
     * for a loan application.
     * Only LOAN_OFFICER and ADMIN can access this endpoint.
     */
    @GetMapping("/loan-applications/{loanApplicationId}/history")
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<EligibilityDecisionHistoryResponse>
    getEligibilityDecisionHistory(
            @PathVariable Long loanApplicationId) {

        EligibilityDecisionHistoryResponse response =
                loanEligibilityService.getEligibilityDecisionHistory(
                        loanApplicationId
                );

        return ResponseEntity.ok(response);
    }
}