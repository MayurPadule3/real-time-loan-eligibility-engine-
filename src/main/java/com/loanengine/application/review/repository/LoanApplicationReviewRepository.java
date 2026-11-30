package com.loanengine.application.review.repository;

import com.loanengine.application.review.entity.LoanApplicationReview;
import com.loanengine.application.review.entity.LoanReviewAction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LoanApplicationReviewRepository extends JpaRepository<LoanApplicationReview, Long> {
    List<LoanApplicationReview> findByLoanApplicationIdOrderByCreatedAtAscIdAsc(Long loanApplicationId);

    boolean existsByLoanApplicationIdAndAction(Long loanApplicationId, LoanReviewAction action);
}
