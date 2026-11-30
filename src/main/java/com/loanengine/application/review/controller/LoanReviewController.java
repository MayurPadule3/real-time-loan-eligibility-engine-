package com.loanengine.application.review.controller;

import com.loanengine.application.review.dto.LoanReviewRequest;
import com.loanengine.application.review.dto.LoanReviewResponse;
import com.loanengine.application.review.service.LoanReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/loan-applications/{applicationId}/reviews")
@PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
public class LoanReviewController {
    private final LoanReviewService loanReviewService;
    public LoanReviewController(LoanReviewService loanReviewService) { this.loanReviewService = loanReviewService; }

    @PostMapping
    public ResponseEntity<LoanReviewResponse> submitReview(
            @PathVariable Long applicationId,
            @Valid @RequestBody LoanReviewRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(loanReviewService.submitReview(applicationId, authentication.getName(), request));
    }

    @GetMapping
    public ResponseEntity<List<LoanReviewResponse>> getReviewHistory(@PathVariable Long applicationId) {
        return ResponseEntity.ok(loanReviewService.getReviewHistory(applicationId));
    }
}
