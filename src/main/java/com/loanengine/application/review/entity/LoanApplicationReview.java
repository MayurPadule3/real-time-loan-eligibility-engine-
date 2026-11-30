package com.loanengine.application.review.entity;

import com.loanengine.application.entity.LoanApplication;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "loan_application_reviews", indexes = {
        @Index(name = "idx_reviews_application_created", columnList = "loan_application_id, created_at"),
        @Index(name = "idx_reviews_reviewer", columnList = "reviewer_user_id")
})
public class LoanApplicationReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_application_id", nullable = false)
    private LoanApplication loanApplication;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_user_id", nullable = false)
    private User reviewer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoanReviewAction action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoanStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoanStatus newStatus;

    @Column(nullable = false, length = 2000)
    private String notes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected LoanApplicationReview() {}

    public LoanApplicationReview(LoanApplication application, User reviewer,
                                 LoanReviewAction action, LoanStatus previousStatus,
                                 LoanStatus newStatus, String notes) {
        this.loanApplication = application;
        this.reviewer = reviewer;
        this.action = action;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.notes = notes;
    }

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public LoanApplication getLoanApplication() { return loanApplication; }
    public User getReviewer() { return reviewer; }
    public LoanReviewAction getAction() { return action; }
    public LoanStatus getPreviousStatus() { return previousStatus; }
    public LoanStatus getNewStatus() { return newStatus; }
    public String getNotes() { return notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
