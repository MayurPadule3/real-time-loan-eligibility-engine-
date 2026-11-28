package com.loanengine.application.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record LoanApplicationSubmittedEvent(
        UUID eventId,
        Long loanApplicationId,
        Long customerId,
        BigDecimal loanAmount,
        String purpose,
        LocalDateTime occurredAt
) {
}