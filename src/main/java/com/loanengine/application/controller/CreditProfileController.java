package com.loanengine.application.controller;

import com.loanengine.application.dto.CreditProfileRequest;
import com.loanengine.application.dto.CreditProfileResponse;
import com.loanengine.application.entity.CreditProfile;
import com.loanengine.application.service.CreditProfileService;
import com.loanengine.application.security.CustomerOwnershipService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/credit-profiles")
public class CreditProfileController {

    private final CreditProfileService creditProfileService;
    private final CustomerOwnershipService customerOwnershipService;

    public CreditProfileController(
            CreditProfileService creditProfileService,
            CustomerOwnershipService customerOwnershipService) {
        this.creditProfileService = creditProfileService;
        this.customerOwnershipService = customerOwnershipService;
    }

    // Create a new credit profile snapshot
    @PostMapping
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<CreditProfileResponse> createCreditProfile(
            @Valid @RequestBody CreditProfileRequest request) {

        CreditProfile profile =
                creditProfileService.createCreditProfile(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CreditProfileResponse.from(profile));
    }

    // Get a credit profile by ID
    @GetMapping("/{id}")
    public ResponseEntity<CreditProfileResponse> getCreditProfileById(
            @PathVariable("id") Long id) {

        CreditProfile profile =
                creditProfileService.getCreditProfileById(id);

        authorizeProfileOwnerOrStaff(profile);

        return ResponseEntity.ok(
                CreditProfileResponse.from(profile)
        );
    }

    // Get all credit profile snapshots for a customer
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#customerId)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<List<CreditProfileResponse>>
    getCreditProfilesByCustomerId(
            @PathVariable("customerId") Long customerId) {

        List<CreditProfileResponse> responses =
                creditProfileService
                        .getCreditProfilesByCustomerId(customerId)
                        .stream()
                        .map(CreditProfileResponse::from)
                        .toList();

        return ResponseEntity.ok(responses);
    }

    // Get the latest credit profile snapshot for a customer
    @GetMapping("/customer/{customerId}/latest")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#customerId)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<CreditProfileResponse> getLatestCreditProfile(
            @PathVariable("customerId") Long customerId) {

        CreditProfile profile =
                creditProfileService.getLatestCreditProfile(customerId);

        return ResponseEntity.ok(
                CreditProfileResponse.from(profile)
        );
    }

    // Authorization check for a credit profile
    private void authorizeProfileOwnerOrStaff(CreditProfile profile) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Access denied");
        }

        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_LOAN_OFFICER")
                                || authority.getAuthority().equals("ROLE_ADMIN"));

        Long customerId = profile.getCustomer().getId();

        boolean isOwner =
                customerOwnershipService.isCurrentCustomer(customerId);

        if (!isStaff && !isOwner) {
            throw new AccessDeniedException("Access denied");
        }
    }
}