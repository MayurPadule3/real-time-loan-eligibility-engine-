package com.loanengine.application.eligibility.dto;

import java.util.List;

public record EligibilityDecisionHistoryResponse(

        Long loanApplicationId,

        List<EligibilityDecisionHistoryItem> history

) {

    public EligibilityDecisionHistoryResponse {
        history = List.copyOf(history);
    }
}