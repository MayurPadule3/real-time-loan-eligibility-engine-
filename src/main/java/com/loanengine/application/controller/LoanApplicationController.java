package com.loanengine.application.controller;

import com.loanengine.application.dto.LoanApplicationRequest;
import com.loanengine.application.dto.LoanApplicationResponse;
import com.loanengine.application.dto.LoanApplicationStatusUpdateRequest;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.service.LoanApplicationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loan-applications")
public class LoanApplicationController {

    private final LoanApplicationService loanApplicationService;

    public LoanApplicationController(
            LoanApplicationService loanApplicationService
    ) {
        this.loanApplicationService = loanApplicationService;
    }

    // Create loan application
    @PostMapping
    @PreAuthorize("""
            hasAnyRole('LOAN_OFFICER', 'ADMIN')
            or @customerOwnershipService.isCurrentCustomer(#request.customerId)
            """)
    public ResponseEntity<LoanApplicationResponse> createLoanApplication(
            @Valid @RequestBody LoanApplicationRequest request
    ) {
        LoanApplicationResponse response =
                loanApplicationService.createLoanApplication(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Update loan application status
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<LoanApplicationResponse>
    updateLoanApplicationStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody LoanApplicationStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(
                loanApplicationService.updateLoanApplicationStatus(id, request)
        );
    }

    // Get all loan applications
    @GetMapping
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<List<LoanApplicationResponse>> getAllLoanApplications() {
        return ResponseEntity.ok(
                loanApplicationService.getAllLoanApplications()
        );
    }

    // Get loan application by ID
    @GetMapping("/{id}")
    @PreAuthorize("""
            @customerOwnershipService.ownsLoanApplication(#id)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<LoanApplicationResponse> getLoanApplicationById(
            @PathVariable("id") Long id
    ) {
        return ResponseEntity.ok(
                loanApplicationService.getLoanApplicationById(id)
        );
    }

    // Get loan applications belonging to a customer
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#customerId)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<List<LoanApplicationResponse>>
    getLoanApplicationsByCustomerId(
            @PathVariable("customerId") Long customerId
    ) {
        return ResponseEntity.ok(
                loanApplicationService.getLoanApplicationsByCustomerId(customerId)
        );
    }

    // Get loan applications by status
    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<List<LoanApplicationResponse>>
    getLoanApplicationsByStatus(
            @PathVariable("status") LoanStatus status
    ) {
        return ResponseEntity.ok(
                loanApplicationService.getLoanApplicationsByStatus(status)
        );
    }
}