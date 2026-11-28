
package com.loanengine.application.controller;

import com.loanengine.application.dto.CustomerLoanApplicationRequest;
import com.loanengine.application.dto.LoanApplicationRequest;
import com.loanengine.application.dto.LoanApplicationResponse;
import com.loanengine.application.dto.LoanApplicationStatusUpdateRequest;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.security.CustomerOwnershipService;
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
    private final CustomerOwnershipService customerOwnershipService;

    public LoanApplicationController(
            LoanApplicationService loanApplicationService,
            CustomerOwnershipService customerOwnershipService) {

        this.loanApplicationService = loanApplicationService;
        this.customerOwnershipService = customerOwnershipService;
    }


    // =====================================================
    // CREATE LOAN APPLICATION - STAFF / AUTHORIZED CUSTOMER
    // =====================================================

    @PostMapping
    @PreAuthorize("""
            hasAnyRole('LOAN_OFFICER', 'ADMIN')
            or @customerOwnershipService.isCurrentCustomer(#request.customerId)
            """)
    public ResponseEntity<LoanApplicationResponse> createLoanApplication(
            @Valid @RequestBody LoanApplicationRequest request) {

        LoanApplicationResponse response =
                loanApplicationService.createLoanApplication(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    // =====================================================
    // CREATE LOAN APPLICATION - AUTHENTICATED CUSTOMER
    // =====================================================

    @PostMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<LoanApplicationResponse> createMyLoanApplication(
            @Valid @RequestBody CustomerLoanApplicationRequest request) {

        // Derive customer identity from authenticated user.
        Long customerId = customerOwnershipService
                .getCurrentCustomer()
                .getId();

        // Convert customer DTO to existing application DTO.
        LoanApplicationRequest loanApplicationRequest =
                new LoanApplicationRequest();

        loanApplicationRequest.setCustomerId(customerId);
        loanApplicationRequest.setLoanAmount(request.getLoanAmount());
        loanApplicationRequest.setInterestRate(request.getInterestRate());
        loanApplicationRequest.setTenureMonths(request.getTenureMonths());
        loanApplicationRequest.setLoanPurpose(request.getLoanPurpose());

        // Reuse existing application creation flow.
        LoanApplicationResponse response =
                loanApplicationService.createLoanApplication(
                        loanApplicationRequest
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    // =====================================================
    // GET LOAN APPLICATIONS - AUTHENTICATED CUSTOMER
    // =====================================================

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<LoanApplicationResponse>>
    getMyLoanApplications() {

        // Resolve authenticated customer's ID securely.
        Long customerId = customerOwnershipService
                .getCurrentCustomer()
                .getId();

        // Return only this customer's applications.
        List<LoanApplicationResponse> applications =
                loanApplicationService.getLoanApplicationsByCustomerId(
                        customerId
                );

        return ResponseEntity.ok(applications);
    }


    // =====================================================
    // UPDATE LOAN APPLICATION STATUS - STAFF ONLY
    // =====================================================

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<LoanApplicationResponse>
    updateLoanApplicationStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody LoanApplicationStatusUpdateRequest request) {

        return ResponseEntity.ok(
                loanApplicationService.updateLoanApplicationStatus(
                        id,
                        request
                )
        );
    }


    // =====================================================
    // GET ALL LOAN APPLICATIONS - STAFF ONLY
    // =====================================================

    @GetMapping
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<List<LoanApplicationResponse>>
    getAllLoanApplications() {

        return ResponseEntity.ok(
                loanApplicationService.getAllLoanApplications()
        );
    }


    // =====================================================
    // GET LOAN APPLICATION BY ID
    // CUSTOMER CAN ACCESS OWN APPLICATION
    // STAFF CAN ACCESS ALL
    // =====================================================

    @GetMapping("/{id}")
    @PreAuthorize("""
            @customerOwnershipService.ownsLoanApplication(#id)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<LoanApplicationResponse>
    getLoanApplicationById(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok(
                loanApplicationService.getLoanApplicationById(id)
        );
    }


    // =====================================================
    // GET LOAN APPLICATIONS BY CUSTOMER ID
    // CUSTOMER CAN ACCESS OWN APPLICATIONS
    // STAFF CAN ACCESS ALL CUSTOMERS
    // =====================================================

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#customerId)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<List<LoanApplicationResponse>>
    getLoanApplicationsByCustomerId(
            @PathVariable("customerId") Long customerId) {

        return ResponseEntity.ok(
                loanApplicationService.getLoanApplicationsByCustomerId(
                        customerId
                )
        );
    }


    // =====================================================
    // GET LOAN APPLICATIONS BY STATUS - STAFF ONLY
    // =====================================================

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<List<LoanApplicationResponse>>
    getLoanApplicationsByStatus(
            @PathVariable("status") LoanStatus status) {

        return ResponseEntity.ok(
                loanApplicationService.getLoanApplicationsByStatus(status)
        );
    }
}
