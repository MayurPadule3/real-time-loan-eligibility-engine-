package com.loanengine.application.eligibility.dto;

import com.loanengine.application.eligibility.model.EligibilityDecision;
import com.loanengine.application.eligibility.model.EligibilityReason;
import com.loanengine.application.scoring.CreditRiskCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record EligibilityDecisionHistoryItem(

        Long id,

        EligibilityDecision decision,

        List<EligibilityReason> reasons,

        BigDecimal debtToIncomeRatio,

        Integer creditScore,

        CreditRiskCategory creditRiskCategory,

        String ruleVersion,

        LocalDateTime evaluatedAt

) {

    public EligibilityDecisionHistoryItem {
        reasons = List.copyOf(reasons);
    }
}