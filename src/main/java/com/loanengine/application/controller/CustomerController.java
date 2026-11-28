package com.loanengine.application.controller;

import com.loanengine.application.dto.CustomerRequest;
import com.loanengine.application.dto.CustomerResponse;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.service.CachedCustomerService;
import com.loanengine.application.service.CustomerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final CachedCustomerService cachedCustomerService;

    public CustomerController(
            CustomerService customerService,
            CachedCustomerService cachedCustomerService) {

        this.customerService = customerService;
        this.cachedCustomerService = cachedCustomerService;
    }

    // Create customer
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public CustomerResponse createCustomer(
            @Valid @RequestBody CustomerRequest request) {

        Customer customer = new Customer(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getDateOfBirth()
        );

        Customer savedCustomer =
                customerService.createCustomer(customer);

        return mapToResponse(savedCustomer);
    }

    // Get customer by ID
    @GetMapping("/{id}")
    @PreAuthorize("""
            @customerOwnershipService.isCurrentCustomer(#id)
            or hasAnyRole('LOAN_OFFICER', 'ADMIN')
            """)
    public CustomerResponse getCustomerById(
            @PathVariable("id") Long id) {

        return cachedCustomerService.getCustomerById(id);
    }

    // Get all customers
    @GetMapping
    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    public List<CustomerResponse> getAllCustomers() {

        return customerService.getAllCustomers()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private CustomerResponse mapToResponse(Customer customer) {

        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhoneNumber(),
                customer.getDateOfBirth(),
                customer.getCreatedAt()
        );
    }
}