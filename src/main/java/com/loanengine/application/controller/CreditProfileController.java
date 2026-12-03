package com.loanengine.application.controller;

import com.loanengine.application.dto.CreditProfileRequest;
import com.loanengine.application.dto.CreditProfileResponse;
import com.loanengine.application.security.CustomerOwnershipService;
import com.loanengine.application.service.CreditProfileService;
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

    public CreditProfileController(CreditProfileService creditProfileService,
                                   CustomerOwnershipService customerOwnershipService) {
        this.creditProfileService = creditProfileService;
        this.customerOwnershipService = customerOwnershipService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public ResponseEntity<CreditProfileResponse> createCreditProfile(
            @Valid @RequestBody CreditProfileRequest request) {
        CreditProfileResponse response = creditProfileService.createCreditProfileResponse(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CreditProfileResponse> getCreditProfileById(@PathVariable("id") Long id) {
        CreditProfileResponse response = creditProfileService.getCreditProfileResponseById(id);
        authorizeProfileOwnerOrStaff(response.customerId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#customerId)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<List<CreditProfileResponse>> getCreditProfilesByCustomerId(
            @PathVariable("customerId") Long customerId) {
        return ResponseEntity.ok(
                creditProfileService.getCreditProfileResponsesByCustomerId(customerId));
    }

    @GetMapping("/customer/{customerId}/latest")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#customerId)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public ResponseEntity<CreditProfileResponse> getLatestCreditProfile(
            @PathVariable("customerId") Long customerId) {
        return ResponseEntity.ok(creditProfileService.getLatestCreditProfileResponse(customerId));
    }

    private void authorizeProfileOwnerOrStaff(Long customerId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Access denied");
        }
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_LOAN_OFFICER")
                        || authority.getAuthority().equals("ROLE_ADMIN"));
        boolean isOwner = customerOwnershipService.isCurrentCustomer(customerId);
        if (!isStaff && !isOwner) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
