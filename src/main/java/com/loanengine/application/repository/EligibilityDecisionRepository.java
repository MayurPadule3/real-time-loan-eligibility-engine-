package com.loanengine.application.repository;

import com.loanengine.application.entity.EligibilityDecisionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EligibilityDecisionRepository
        extends JpaRepository<EligibilityDecisionEntity, Long> {

    List<EligibilityDecisionEntity>
    findByLoanApplication_IdOrderByEvaluatedAtDesc(
            Long loanApplicationId
    );
}