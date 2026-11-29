package com.loanengine.application.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "loanengine.kafka.consumer.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class LoanApplicationEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(LoanApplicationEventConsumer.class);

    @KafkaListener(
            topics = "loan-application-events",
            groupId = "loan-engine-group"
    )
    public void consumeLoanApplicationSubmitted(
            LoanApplicationSubmittedEvent event) {

        log.info("Received Loan Application Submitted Event");
        log.info("Event ID: {}", event.eventId());
        log.info("Loan Application ID: {}", event.loanApplicationId());
        log.info("Customer ID: {}", event.customerId());
        log.info("Loan Amount: {}", event.loanAmount());
        log.info("Purpose: {}", event.purpose());
        log.info("Occurred At: {}", event.occurredAt());
    }
}