package com.loanengine.application.service;

import com.loanengine.application.dto.LoanApplicationStatusUpdateRequest;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.event.LoanApplicationEventProducer;
import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
import com.loanengine.application.exception.ResourceNotFoundException;
import com.loanengine.application.repository.CustomerRepository;
import com.loanengine.application.repository.LoanApplicationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoanApplicationServiceStatusTest {

    private LoanApplicationRepository loanApplicationRepository;
    private CustomerRepository customerRepository;
    private LoanApplicationStatusWorkflow statusWorkflow;
    private LoanApplicationEventProducer eventProducer;
    private LoanApplicationService loanApplicationService;

    private LoanApplication loanApplication;
    private Customer customer;

    @BeforeEach
    void setUp() {

        loanApplicationRepository = mock(LoanApplicationRepository.class);
        customerRepository = mock(CustomerRepository.class);
        statusWorkflow = new LoanApplicationStatusWorkflow();
        eventProducer = mock(LoanApplicationEventProducer.class);

        loanApplicationService = new LoanApplicationService(
                loanApplicationRepository,
                customerRepository,
                statusWorkflow,
                eventProducer
        );

        loanApplication = mock(LoanApplication.class);
        customer = mock(Customer.class);

        // Mock customer relationship
        when(customer.getId()).thenReturn(1L);
        when(loanApplication.getCustomer()).thenReturn(customer);

        // Mock loan application details
        when(loanApplication.getId()).thenReturn(1L);
        when(loanApplication.getStatus()).thenReturn(LoanStatus.PENDING);
        when(loanApplication.getLoanAmount())
                .thenReturn(new BigDecimal("500000"));
        when(loanApplication.getInterestRate())
                .thenReturn(new BigDecimal("10.5"));
        when(loanApplication.getTenureMonths()).thenReturn(60);
        when(loanApplication.getLoanPurpose()).thenReturn("Home Loan");
        when(loanApplication.getCreatedAt())
                .thenReturn(LocalDateTime.now());
        when(loanApplication.getUpdatedAt())
                .thenReturn(LocalDateTime.now());
    }

    @Test
    void shouldUpdatePendingToUnderReview() {

        LoanApplicationStatusUpdateRequest request =
                new LoanApplicationStatusUpdateRequest();

        request.setStatus(LoanStatus.UNDER_REVIEW);

        when(loanApplicationRepository.findById(1L))
                .thenReturn(Optional.of(loanApplication));

        when(loanApplicationRepository.save(loanApplication))
                .thenReturn(loanApplication);

        assertDoesNotThrow(() ->
                loanApplicationService.updateLoanApplicationStatus(
                        1L,
                        request
                )
        );

        verify(loanApplication).setStatus(LoanStatus.UNDER_REVIEW);
        verify(loanApplicationRepository).save(loanApplication);
    }

    @Test
    void shouldUpdatePendingToCancelled() {

        LoanApplicationStatusUpdateRequest request =
                new LoanApplicationStatusUpdateRequest();

        request.setStatus(LoanStatus.CANCELLED);

        when(loanApplicationRepository.findById(1L))
                .thenReturn(Optional.of(loanApplication));

        when(loanApplicationRepository.save(loanApplication))
                .thenReturn(loanApplication);

        assertDoesNotThrow(() ->
                loanApplicationService.updateLoanApplicationStatus(
                        1L,
                        request
                )
        );

        verify(loanApplication).setStatus(LoanStatus.CANCELLED);
        verify(loanApplicationRepository).save(loanApplication);
    }

    @Test
    void shouldThrowExceptionWhenLoanApplicationNotFound() {

        LoanApplicationStatusUpdateRequest request =
                new LoanApplicationStatusUpdateRequest();

        request.setStatus(LoanStatus.UNDER_REVIEW);

        when(loanApplicationRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> loanApplicationService.updateLoanApplicationStatus(
                        999L,
                        request
                )
        );

        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidTransitionToApproved() {

        LoanApplicationStatusUpdateRequest request =
                new LoanApplicationStatusUpdateRequest();

        request.setStatus(LoanStatus.APPROVED);

        when(loanApplicationRepository.findById(1L))
                .thenReturn(Optional.of(loanApplication));

        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> loanApplicationService.updateLoanApplicationStatus(
                        1L,
                        request
                )
        );

        verify(loanApplicationRepository, never()).save(any());
        verify(loanApplication, never()).setStatus(LoanStatus.APPROVED);
    }

    @Test
    void shouldRejectInvalidTransitionToRejected() {

        LoanApplicationStatusUpdateRequest request =
                new LoanApplicationStatusUpdateRequest();

        request.setStatus(LoanStatus.REJECTED);

        when(loanApplicationRepository.findById(1L))
                .thenReturn(Optional.of(loanApplication));

        assertThrows(
                InvalidLoanStatusTransitionException.class,
                () -> loanApplicationService.updateLoanApplicationStatus(
                        1L,
                        request
                )
        );

        verify(loanApplicationRepository, never()).save(any());
        verify(loanApplication, never()).setStatus(LoanStatus.REJECTED);
    }
}