package com.loanengine.application.review.service;

import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.entity.User;
import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
import com.loanengine.application.exception.ResourceNotFoundException;
import com.loanengine.application.repository.LoanApplicationRepository;
import com.loanengine.application.repository.UserRepository;
import com.loanengine.application.review.dto.LoanReviewRequest;
import com.loanengine.application.review.entity.LoanApplicationReview;
import com.loanengine.application.review.entity.LoanReviewAction;
import com.loanengine.application.review.repository.LoanApplicationReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoanReviewServiceTest {
    private LoanApplicationRepository applicationRepository;
    private UserRepository userRepository;
    private LoanApplicationReviewRepository reviewRepository;
    private LoanReviewService service;
    private LoanApplication application;
    private User reviewer;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(LoanApplicationRepository.class);
        userRepository = mock(UserRepository.class);
        reviewRepository = mock(LoanApplicationReviewRepository.class);
        service = new LoanReviewService(applicationRepository, userRepository, reviewRepository);
        application = mock(LoanApplication.class);
        reviewer = mock(User.class);
        when(application.getId()).thenReturn(10L);
        when(application.getStatus()).thenReturn(LoanStatus.PENDING);
        when(reviewer.getId()).thenReturn(20L);
        when(reviewer.getEmail()).thenReturn("officer@example.com");
        when(applicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(userRepository.findByEmail("officer@example.com")).thenReturn(Optional.of(reviewer));
        when(reviewRepository.save(any(LoanApplicationReview.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void startsReviewAndPersistsAuditRecord() {
        LoanReviewRequest request = request(LoanReviewAction.START_REVIEW, "Initial document review completed.");
        var response = service.submitReview(10L, "officer@example.com", request);
        verify(application).setStatus(LoanStatus.UNDER_REVIEW);
        verify(applicationRepository).save(application);
        verify(reviewRepository).save(any(LoanApplicationReview.class));
        assertEquals(LoanReviewAction.START_REVIEW, response.action());
        assertEquals(LoanStatus.PENDING, response.previousStatus());
        assertEquals(LoanStatus.UNDER_REVIEW, response.newStatus());
        assertEquals(20L, response.reviewerUserId());
        assertEquals("officer@example.com", response.reviewerEmail());
    }

    @Test
    void approvesApplicationOnlyWhenUnderReview() {
        when(application.getStatus()).thenReturn(LoanStatus.UNDER_REVIEW);
        var response = service.submitReview(10L, "officer@example.com",
                request(LoanReviewAction.APPROVE, "Documents verified and approval recommended."));
        verify(application).setStatus(LoanStatus.APPROVED);
        assertEquals(LoanStatus.APPROVED, response.newStatus());
    }

    @Test
    void rejectsApplicationOnlyWhenUnderReview() {
        when(application.getStatus()).thenReturn(LoanStatus.UNDER_REVIEW);
        var response = service.submitReview(10L, "officer@example.com",
                request(LoanReviewAction.REJECT, "Income documents are insufficient for this loan."));
        verify(application).setStatus(LoanStatus.REJECTED);
        assertEquals(LoanStatus.REJECTED, response.newStatus());
    }

    @Test
    void rejectsApprovalFromPendingStatus() {
        assertThrows(InvalidLoanStatusTransitionException.class, () -> service.submitReview(10L,
                "officer@example.com", request(LoanReviewAction.APPROVE, "Valid review notes here.")));
        verify(application, never()).setStatus(any());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void rejectsRepeatedStartReview() {
        when(application.getStatus()).thenReturn(LoanStatus.UNDER_REVIEW);
        assertThrows(InvalidLoanStatusTransitionException.class, () -> service.submitReview(10L,
                "officer@example.com", request(LoanReviewAction.START_REVIEW, "Repeated review start attempt.")));
    }

    @Test
    void throwsWhenApplicationDoesNotExist() {
        when(applicationRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.submitReview(999L,
                "officer@example.com", request(LoanReviewAction.START_REVIEW, "Application review initiated.")));
    }

    @Test
    void throwsWhenReviewerAccountCannotBeResolved() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.submitReview(10L,
                "unknown@example.com", request(LoanReviewAction.START_REVIEW, "Application review initiated.")));
    }

    private LoanReviewRequest request(LoanReviewAction action, String notes) {
        LoanReviewRequest request = new LoanReviewRequest();
        request.setAction(action);
        request.setNotes(notes);
        return request;
    }
}
