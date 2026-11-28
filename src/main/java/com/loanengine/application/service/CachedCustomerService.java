package com.loanengine.application.service;

import com.loanengine.application.dto.CustomerResponse;
import com.loanengine.application.entity.Customer;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CachedCustomerService {

    private final CustomerService customerService;

    public CachedCustomerService(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Cacheable(
            cacheNames = "customerById",
            key = "#id"
    )
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {

        Customer customer = customerService.getCustomerById(id);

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