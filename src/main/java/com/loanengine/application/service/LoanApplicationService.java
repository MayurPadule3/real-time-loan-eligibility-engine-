package com.loanengine.application.service;

import com.loanengine.application.dto.LoanApplicationRequest;
import com.loanengine.application.dto.LoanApplicationResponse;
import com.loanengine.application.dto.LoanApplicationStatusUpdateRequest;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.event.LoanApplicationEventProducer;
import com.loanengine.application.event.LoanApplicationSubmittedEvent;
import com.loanengine.application.exception.ResourceNotFoundException;
import com.loanengine.application.repository.CustomerRepository;
import com.loanengine.application.repository.LoanApplicationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class LoanApplicationService {

    private final LoanApplicationRepository loanApplicationRepository;
    private final CustomerRepository customerRepository;
    private final LoanApplicationStatusWorkflow statusWorkflow;
    private final LoanApplicationEventProducer eventProducer;

    public LoanApplicationService(
            LoanApplicationRepository loanApplicationRepository,
            CustomerRepository customerRepository,
            LoanApplicationStatusWorkflow statusWorkflow,
            LoanApplicationEventProducer eventProducer
    ) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.customerRepository = customerRepository;
        this.statusWorkflow = statusWorkflow;
        this.eventProducer = eventProducer;
    }

    // Create a new loan application
    public LoanApplicationResponse createLoanApplication(
            LoanApplicationRequest request
    ) {

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + request.getCustomerId()
                ));

        LoanApplication loanApplication = new LoanApplication(
                customer,
                request.getLoanAmount(),
                request.getInterestRate(),
                request.getTenureMonths(),
                request.getLoanPurpose()
        );

        LoanApplication savedApplication =
                loanApplicationRepository.save(loanApplication);

        // Create event after the application is saved
        LoanApplicationSubmittedEvent event =
                new LoanApplicationSubmittedEvent(
                        UUID.randomUUID(),
                        savedApplication.getId(),
                        customer.getId(),
                        savedApplication.getLoanAmount(),
                        savedApplication.getLoanPurpose(),
                        LocalDateTime.now()
                );

        // Publish event to Kafka
        eventProducer.publishLoanApplicationSubmitted(event);

        return mapToResponse(savedApplication);
    }

    // Update loan application status through validated workflow
    public LoanApplicationResponse updateLoanApplicationStatus(
            Long loanApplicationId,
            LoanApplicationStatusUpdateRequest request
    ) {

        LoanApplication loanApplication =
                loanApplicationRepository.findById(loanApplicationId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Loan application not found with ID: "
                                        + loanApplicationId
                        ));

        LoanStatus currentStatus = loanApplication.getStatus();
        LoanStatus newStatus = request.getStatus();

        // Validate the requested transition
        statusWorkflow.validateTransition(currentStatus, newStatus);

        // Apply the validated transition
        loanApplication.setStatus(newStatus);

        LoanApplication updatedApplication =
                loanApplicationRepository.save(loanApplication);

        return mapToResponse(updatedApplication);
    }

    // Get a loan application by ID
    @Transactional(readOnly = true)
    public LoanApplicationResponse getLoanApplicationById(Long id) {

        LoanApplication loanApplication =
                loanApplicationRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Loan application not found with ID: " + id
                        ));

        return mapToResponse(loanApplication);
    }

    // Get all loan applications
    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> getAllLoanApplications() {

        return loanApplicationRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get loan applications belonging to a customer
    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> getLoanApplicationsByCustomerId(
            Long customerId
    ) {

        customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + customerId
                ));

        return loanApplicationRepository.findByCustomerId(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get loan applications by status
    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> getLoanApplicationsByStatus(
            LoanStatus status
    ) {

        return loanApplicationRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Convert entity into response DTO
    private LoanApplicationResponse mapToResponse(
            LoanApplication loanApplication
    ) {

        return new LoanApplicationResponse(
                loanApplication.getId(),
                loanApplication.getCustomer().getId(),
                loanApplication.getLoanAmount(),
                loanApplication.getInterestRate(),
                loanApplication.getTenureMonths(),
                loanApplication.getLoanPurpose(),
                loanApplication.getStatus(),
                loanApplication.getCreatedAt(),
                loanApplication.getUpdatedAt()
        );
    }
}