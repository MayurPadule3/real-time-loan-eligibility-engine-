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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanApplicationServiceTest {

    @Mock
    private LoanApplicationRepository loanApplicationRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private LoanApplicationStatusWorkflow statusWorkflow;

    @Mock
    private LoanApplicationEventProducer eventProducer;

    @InjectMocks
    private LoanApplicationService loanApplicationService;

    private Customer customer;
    private LoanApplication loanApplication;
    private LoanApplicationRequest loanApplicationRequest;

    private final Long customerId = 10L;
    private final Long loanApplicationId = 1L;

    private final BigDecimal loanAmount =
            new BigDecimal("500000.00");

    private final BigDecimal interestRate =
            new BigDecimal("10.50");

    private final Integer tenureMonths = 60;

    private final String loanPurpose = "HOME";

    private final LocalDateTime createdAt =
            LocalDateTime.of(2026, 11, 28, 10, 30);

    private final LocalDateTime updatedAt =
            LocalDateTime.of(2026, 11, 28, 11, 30);

    @BeforeEach
    void setUp() {

        customer = mock(Customer.class);
        loanApplication = mock(LoanApplication.class);
        loanApplicationRequest = mock(LoanApplicationRequest.class);

    }

    /**
     * Configures the request with valid loan application data.
     */
    private void configureValidRequest() {

        when(loanApplicationRequest.getCustomerId())
                .thenReturn(customerId);

        when(loanApplicationRequest.getLoanAmount())
                .thenReturn(loanAmount);

        when(loanApplicationRequest.getInterestRate())
                .thenReturn(interestRate);

        when(loanApplicationRequest.getTenureMonths())
                .thenReturn(tenureMonths);

        when(loanApplicationRequest.getLoanPurpose())
                .thenReturn(loanPurpose);
    }

    /**
     * Configures entity values required by mapToResponse().
     */
    private void configureLoanApplicationResponseMapping() {

        when(loanApplication.getId())
                .thenReturn(loanApplicationId);

        when(loanApplication.getCustomer())
                .thenReturn(customer);

        when(customer.getId())
                .thenReturn(customerId);

        when(loanApplication.getLoanAmount())
                .thenReturn(loanAmount);

        when(loanApplication.getInterestRate())
                .thenReturn(interestRate);

        when(loanApplication.getTenureMonths())
                .thenReturn(tenureMonths);

        when(loanApplication.getLoanPurpose())
                .thenReturn(loanPurpose);

        when(loanApplication.getStatus())
                .thenReturn(LoanStatus.PENDING);

        when(loanApplication.getCreatedAt())
                .thenReturn(createdAt);

        when(loanApplication.getUpdatedAt())
                .thenReturn(updatedAt);
    }

    // ---------------------------------------------------------
    // CREATE LOAN APPLICATION
    // ---------------------------------------------------------

    @Test
    void createLoanApplicationShouldSaveApplicationAndPublishEvent() {

        // Arrange
        configureValidRequest();
        configureLoanApplicationResponseMapping();

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(loanApplicationRepository.save(any(LoanApplication.class)))
                .thenReturn(loanApplication);

        // Act
        LoanApplicationResponse response =
                loanApplicationService.createLoanApplication(
                        loanApplicationRequest
                );

        // Assert
        assertNotNull(response);

        verify(customerRepository)
                .findById(customerId);

        verify(loanApplicationRepository)
                .save(any(LoanApplication.class));

        verify(eventProducer)
                .publishLoanApplicationSubmitted(
                        any(LoanApplicationSubmittedEvent.class)
                );
    }

    @Test
    void createLoanApplicationShouldSaveApplicationWithCorrectData() {

        // Arrange
        configureValidRequest();

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(loanApplicationRepository.save(any(LoanApplication.class)))
                .thenAnswer(invocation -> {

                    LoanApplication application =
                            invocation.getArgument(0);

                    return application;
                });

        when(customer.getId())
                .thenReturn(customerId);

        // Act
        loanApplicationService.createLoanApplication(
                loanApplicationRequest
        );

        // Assert
        ArgumentCaptor<LoanApplication> captor =
                ArgumentCaptor.forClass(LoanApplication.class);

        verify(loanApplicationRepository)
                .save(captor.capture());

        LoanApplication savedApplication =
                captor.getValue();

        assertNotNull(savedApplication);

        assertSame(
                customer,
                savedApplication.getCustomer()
        );

        assertEquals(
                loanAmount,
                savedApplication.getLoanAmount()
        );

        assertEquals(
                interestRate,
                savedApplication.getInterestRate()
        );

        assertEquals(
                tenureMonths,
                savedApplication.getTenureMonths()
        );

        assertEquals(
                loanPurpose,
                savedApplication.getLoanPurpose()
        );

        assertEquals(
                LoanStatus.PENDING,
                savedApplication.getStatus()
        );

        verify(eventProducer)
                .publishLoanApplicationSubmitted(
                        any(LoanApplicationSubmittedEvent.class)
                );
    }

    @Test
    void createLoanApplicationShouldPublishEventAfterSavingApplication() {

        // Arrange
        configureValidRequest();

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(customer.getId())
                .thenReturn(customerId);

        when(loanApplicationRepository.save(any(LoanApplication.class)))
                .thenReturn(loanApplication);

        configureLoanApplicationResponseMapping();

        // Act
        loanApplicationService.createLoanApplication(
                loanApplicationRequest
        );

        // Assert
        var inOrder = inOrder(
                loanApplicationRepository,
                eventProducer
        );

        inOrder.verify(loanApplicationRepository)
                .save(any(LoanApplication.class));

        inOrder.verify(eventProducer)
                .publishLoanApplicationSubmitted(
                        any(LoanApplicationSubmittedEvent.class)
                );
    }

    @Test
    void createLoanApplicationShouldThrowExceptionWhenCustomerDoesNotExist() {

        // Arrange
        when(loanApplicationRequest.getCustomerId())
                .thenReturn(customerId);

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> loanApplicationService.createLoanApplication(
                        loanApplicationRequest
                )
        );

        verify(customerRepository)
                .findById(customerId);

        verifyNoInteractions(
                loanApplicationRepository,
                eventProducer
        );
    }

    // ---------------------------------------------------------
    // UPDATE LOAN APPLICATION STATUS
    // ---------------------------------------------------------

    @Test
    void updateLoanApplicationStatusShouldUpdateStatusSuccessfully() {

        // Arrange
        LoanApplicationStatusUpdateRequest request =
                mock(LoanApplicationStatusUpdateRequest.class);

        when(request.getStatus())
                .thenReturn(LoanStatus.UNDER_REVIEW);

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        when(loanApplication.getStatus())
                .thenReturn(LoanStatus.PENDING);

        configureLoanApplicationResponseMapping();

        when(loanApplicationRepository.save(loanApplication))
                .thenReturn(loanApplication);

        // Act
        LoanApplicationResponse response =
                loanApplicationService.updateLoanApplicationStatus(
                        loanApplicationId,
                        request
                );

        // Assert
        assertNotNull(response);

        verify(loanApplicationRepository)
                .findById(loanApplicationId);

        verify(statusWorkflow)
                .validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.UNDER_REVIEW
                );

        verify(loanApplication)
                .setStatus(LoanStatus.UNDER_REVIEW);

        verify(loanApplicationRepository)
                .save(loanApplication);
    }

    @Test
    void updateLoanApplicationStatusShouldThrowExceptionWhenApplicationDoesNotExist() {

        // Arrange
        LoanApplicationStatusUpdateRequest request =
                mock(LoanApplicationStatusUpdateRequest.class);

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> loanApplicationService.updateLoanApplicationStatus(
                        loanApplicationId,
                        request
                )
        );

        verify(loanApplicationRepository)
                .findById(loanApplicationId);

        verifyNoInteractions(statusWorkflow);
    }

    @Test
    void updateLoanApplicationStatusShouldValidateTransitionBeforeSaving() {

        // Arrange
        LoanApplicationStatusUpdateRequest request =
                mock(LoanApplicationStatusUpdateRequest.class);

        when(request.getStatus())
                .thenReturn(LoanStatus.APPROVED);

        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        when(loanApplication.getStatus())
                .thenReturn(LoanStatus.PENDING);

        configureLoanApplicationResponseMapping();

        when(loanApplicationRepository.save(loanApplication))
                .thenReturn(loanApplication);

        // Act
        loanApplicationService.updateLoanApplicationStatus(
                loanApplicationId,
                request
        );

        // Assert
        var inOrder = inOrder(
                statusWorkflow,
                loanApplication,
                loanApplicationRepository
        );

        inOrder.verify(statusWorkflow)
                .validateTransition(
                        LoanStatus.PENDING,
                        LoanStatus.APPROVED
                );

        inOrder.verify(loanApplication)
                .setStatus(LoanStatus.APPROVED);

        inOrder.verify(loanApplicationRepository)
                .save(loanApplication);
    }

    // ---------------------------------------------------------
    // GET LOAN APPLICATION BY ID
    // ---------------------------------------------------------

    @Test
    void getLoanApplicationByIdShouldReturnApplication() {

        // Arrange
        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.of(loanApplication));

        configureLoanApplicationResponseMapping();

        // Act
        LoanApplicationResponse response =
                loanApplicationService.getLoanApplicationById(
                        loanApplicationId
                );

        // Assert
        assertNotNull(response);

        verify(loanApplicationRepository)
                .findById(loanApplicationId);
    }

    @Test
    void getLoanApplicationByIdShouldThrowExceptionWhenApplicationDoesNotExist() {

        // Arrange
        when(loanApplicationRepository.findById(loanApplicationId))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> loanApplicationService.getLoanApplicationById(
                        loanApplicationId
                )
        );

        verify(loanApplicationRepository)
                .findById(loanApplicationId);
    }

    // ---------------------------------------------------------
    // GET ALL LOAN APPLICATIONS
    // ---------------------------------------------------------

    @Test
    void getAllLoanApplicationsShouldReturnAllApplications() {

        // Arrange
        LoanApplication secondApplication =
                mock(LoanApplication.class);

        when(loanApplicationRepository.findAll())
                .thenReturn(List.of(
                        loanApplication,
                        secondApplication
                ));

        configureLoanApplicationResponseMapping();

        when(secondApplication.getId())
                .thenReturn(2L);

        when(secondApplication.getCustomer())
                .thenReturn(customer);

        when(secondApplication.getLoanAmount())
                .thenReturn(new BigDecimal("300000.00"));

        when(secondApplication.getInterestRate())
                .thenReturn(new BigDecimal("9.50"));

        when(secondApplication.getTenureMonths())
                .thenReturn(36);

        when(secondApplication.getLoanPurpose())
                .thenReturn("PERSONAL");

        when(secondApplication.getStatus())
                .thenReturn(LoanStatus.PENDING);

        when(secondApplication.getCreatedAt())
                .thenReturn(createdAt);

        when(secondApplication.getUpdatedAt())
                .thenReturn(updatedAt);

        // Act
        List<LoanApplicationResponse> responses =
                loanApplicationService.getAllLoanApplications();

        // Assert
        assertNotNull(responses);

        assertEquals(2, responses.size());

        verify(loanApplicationRepository)
                .findAll();
    }

    @Test
    void getAllLoanApplicationsShouldReturnEmptyListWhenNoApplicationsExist() {

        // Arrange
        when(loanApplicationRepository.findAll())
                .thenReturn(List.of());

        // Act
        List<LoanApplicationResponse> responses =
                loanApplicationService.getAllLoanApplications();

        // Assert
        assertNotNull(responses);

        assertTrue(responses.isEmpty());

        verify(loanApplicationRepository)
                .findAll();
    }

    // ---------------------------------------------------------
    // GET APPLICATIONS BY CUSTOMER
    // ---------------------------------------------------------

    @Test
    void getLoanApplicationsByCustomerIdShouldReturnCustomerApplications() {

        // Arrange
        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(loanApplicationRepository.findByCustomerId(customerId))
                .thenReturn(List.of(loanApplication));

        configureLoanApplicationResponseMapping();

        // Act
        List<LoanApplicationResponse> responses =
                loanApplicationService.getLoanApplicationsByCustomerId(
                        customerId
                );

        // Assert
        assertNotNull(responses);

        assertEquals(1, responses.size());

        verify(customerRepository)
                .findById(customerId);

        verify(loanApplicationRepository)
                .findByCustomerId(customerId);
    }

    @Test
    void getLoanApplicationsByCustomerIdShouldReturnEmptyListWhenCustomerHasNoApplications() {

        // Arrange
        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(loanApplicationRepository.findByCustomerId(customerId))
                .thenReturn(List.of());

        // Act
        List<LoanApplicationResponse> responses =
                loanApplicationService.getLoanApplicationsByCustomerId(
                        customerId
                );

        // Assert
        assertNotNull(responses);

        assertTrue(responses.isEmpty());

        verify(customerRepository)
                .findById(customerId);

        verify(loanApplicationRepository)
                .findByCustomerId(customerId);
    }

    @Test
    void getLoanApplicationsByCustomerIdShouldThrowExceptionWhenCustomerDoesNotExist() {

        // Arrange
        when(customerRepository.findById(customerId))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> loanApplicationService.getLoanApplicationsByCustomerId(
                        customerId
                )
        );

        verify(customerRepository)
                .findById(customerId);

        verifyNoInteractions(loanApplicationRepository);
    }

    // ---------------------------------------------------------
    // GET APPLICATIONS BY STATUS
    // ---------------------------------------------------------

    @Test
    void getLoanApplicationsByStatusShouldReturnApplicationsWithRequestedStatus() {

        // Arrange
        LoanStatus status = LoanStatus.PENDING;

        when(loanApplicationRepository.findByStatus(status))
                .thenReturn(List.of(loanApplication));

        configureLoanApplicationResponseMapping();

        // Act
        List<LoanApplicationResponse> responses =
                loanApplicationService.getLoanApplicationsByStatus(
                        status
                );

        // Assert
        assertNotNull(responses);

        assertEquals(1, responses.size());

        verify(loanApplicationRepository)
                .findByStatus(status);
    }

    @Test
    void getLoanApplicationsByStatusShouldReturnEmptyListWhenNoApplicationsExist() {

        // Arrange
        LoanStatus status = LoanStatus.REJECTED;

        when(loanApplicationRepository.findByStatus(status))
                .thenReturn(List.of());

        // Act
        List<LoanApplicationResponse> responses =
                loanApplicationService.getLoanApplicationsByStatus(
                        status
                );

        // Assert
        assertNotNull(responses);

        assertTrue(responses.isEmpty());

        verify(loanApplicationRepository)
                .findByStatus(status);
    }
}