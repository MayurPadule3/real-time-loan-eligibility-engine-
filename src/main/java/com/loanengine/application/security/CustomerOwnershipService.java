package com.loanengine.application.security;

import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.repository.CustomerRepository;
import com.loanengine.application.repository.LoanApplicationRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
     * Checks whether the authenticated user owns
     * the specified customer ID.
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
     * Returns the Customer profile belonging to the authenticated user.
     *
     * If the profile does not exist, it is automatically created
     * using the authenticated user's email.
     *
     * This supports older accounts that were registered before
     * automatic Customer profile creation was implemented.
     */
    @Transactional
    public Customer getCurrentCustomer() {

        String authenticatedEmail = getAuthenticatedEmail();

        if (authenticatedEmail == null) {

            throw new AccessDeniedException(
                    "Authenticated customer could not be identified."
            );
        }

        return customerRepository.findByEmail(authenticatedEmail)
                .orElseGet(() -> {

                    Customer customer = new Customer(
                            null,
                            null,
                            authenticatedEmail,
                            null,
                            null
                    );

                    return customerRepository.save(customer);
                });
    }

    /**
     * Checks whether the authenticated user owns
     * the specified loan application.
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
     * Gets the authenticated user's email from SecurityContext.
     */
    private String getAuthenticatedEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal() == null) {

            return null;
        }

        String email = authentication.getName();

        if (email == null || email.isBlank()) {
            return null;
        }

        return email.trim().toLowerCase();
    }
}