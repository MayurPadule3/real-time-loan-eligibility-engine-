package com.loanengine.application.security;

import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.repository.CustomerRepository;
import com.loanengine.application.repository.LoanApplicationRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service("customerOwnershipService")
public class CustomerOwnershipService {

    private final CustomerRepository customerRepository;
    private final LoanApplicationRepository loanApplicationRepository;

    public CustomerOwnershipService(
            CustomerRepository customerRepository,
            LoanApplicationRepository loanApplicationRepository
    ) {
        this.customerRepository = customerRepository;
        this.loanApplicationRepository = loanApplicationRepository;
    }

    /**
     * Checks whether the authenticated user owns the specified customer ID.
     */
    public boolean isCurrentCustomer(Long customerId) {

        String authenticatedEmail = getAuthenticatedEmail();

        if (authenticatedEmail == null || customerId == null) {
            return false;
        }

        return customerRepository.findByEmail(authenticatedEmail)
                .map(Customer::getId)
                .filter(customerId::equals)
                .isPresent();
    }

/**
 * Returns the Customer entity belonging to the authenticated user.
 */
public Customer getCurrentCustomer() {

    String authenticatedEmail = getAuthenticatedEmail();

    if (authenticatedEmail == null) {
        throw new org.springframework.security.access.AccessDeniedException(
                "Authenticated customer could not be identified."
        );
    }

    return customerRepository.findByEmail(authenticatedEmail)
            .orElseThrow(() ->
                    new org.springframework.security.access.AccessDeniedException(
                            "No customer profile found for the authenticated user."
                    )
            );
}

    /**
     * Checks whether the authenticated user owns the specified loan application.
     */
    public boolean ownsLoanApplication(Long loanApplicationId) {

        String authenticatedEmail = getAuthenticatedEmail();

        if (authenticatedEmail == null || loanApplicationId == null) {
            return false;
        }

        return loanApplicationRepository.findById(loanApplicationId)
                .map(LoanApplication::getCustomer)
                .map(Customer::getEmail)
                .map(email -> email.equalsIgnoreCase(authenticatedEmail))
                .orElse(false);
    }

    /**
     * Returns the authenticated user's email from the SecurityContext.
     */
    private String getAuthenticatedEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal() == null) {
            return null;
        }

        return authentication.getName();
    }
}