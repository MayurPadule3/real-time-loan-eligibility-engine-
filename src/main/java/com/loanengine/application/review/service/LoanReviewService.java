package com.loanengine.application.review.service;

import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.entity.User;
import com.loanengine.application.exception.InvalidLoanStatusTransitionException;
import com.loanengine.application.exception.ResourceNotFoundException;
import com.loanengine.application.repository.LoanApplicationRepository;
import com.loanengine.application.repository.UserRepository;
import com.loanengine.application.review.dto.LoanReviewRequest;
import com.loanengine.application.review.dto.LoanReviewResponse;
import com.loanengine.application.review.entity.LoanApplicationReview;
import com.loanengine.application.review.entity.LoanReviewAction;
import com.loanengine.application.review.repository.LoanApplicationReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class LoanReviewService {
    private final LoanApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final LoanApplicationReviewRepository reviewRepository;

    public LoanReviewService(LoanApplicationRepository applicationRepository,
                             UserRepository userRepository,
                             LoanApplicationReviewRepository reviewRepository) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
    }

    public LoanReviewResponse submitReview(Long applicationId, String reviewerEmail,
                                          LoanReviewRequest request) {
        LoanApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found with ID: " + applicationId));
        User reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated reviewer account not found"));

        LoanStatus previous = application.getStatus();
        LoanStatus next = switch (request.getAction()) {
            case START_REVIEW -> {
                if (previous != LoanStatus.PENDING) {
                    throw invalid(previous, request.getAction());
                }
                yield LoanStatus.UNDER_REVIEW;
            }
            case APPROVE -> {
                if (previous != LoanStatus.UNDER_REVIEW) {
                    throw invalid(previous, request.getAction());
                }
                yield LoanStatus.APPROVED;
            }
            case REJECT -> {
                if (previous != LoanStatus.UNDER_REVIEW) {
                    throw invalid(previous, request.getAction());
                }
                yield LoanStatus.REJECTED;
            }
        };

        application.setStatus(next);
        applicationRepository.save(application);
        LoanApplicationReview review = reviewRepository.save(new LoanApplicationReview(
                application, reviewer, request.getAction(), previous, next, request.getNotes().trim()));
        return map(review);
    }

    @Transactional(readOnly = true)
    public List<LoanReviewResponse> getReviewHistory(Long applicationId) {
        if (!applicationRepository.existsById(applicationId)) {
            throw new ResourceNotFoundException("Loan application not found with ID: " + applicationId);
        }
        return reviewRepository.findByLoanApplicationIdOrderByCreatedAtAscIdAsc(applicationId)
                .stream().map(this::map).toList();
    }

    private InvalidLoanStatusTransitionException invalid(LoanStatus status, LoanReviewAction action) {
        return new InvalidLoanStatusTransitionException("Review action " + action + " is not allowed for application status " + status);
    }

    private LoanReviewResponse map(LoanApplicationReview review) {
        return new LoanReviewResponse(review.getId(), review.getLoanApplication().getId(),
                review.getReviewer().getId(), review.getReviewer().getEmail(), review.getAction(),
                review.getPreviousStatus(), review.getNewStatus(), review.getNotes(), review.getCreatedAt());
    }
}
