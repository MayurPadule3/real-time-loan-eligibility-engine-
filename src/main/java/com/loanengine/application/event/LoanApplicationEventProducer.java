package com.loanengine.application.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

@Component
public class LoanApplicationEventProducer {

    private static final Logger log =
            LoggerFactory.getLogger(LoanApplicationEventProducer.class);

    private static final String TOPIC = "loan-application-events";

    private final KafkaTemplate<String, LoanApplicationSubmittedEvent> kafkaTemplate;

    @Value("${loanengine.kafka.enabled:true}")
    private boolean kafkaEnabled;

    public LoanApplicationEventProducer(
            KafkaTemplate<String, LoanApplicationSubmittedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishLoanApplicationSubmitted(
            LoanApplicationSubmittedEvent event) {

        if (!kafkaEnabled) {
            log.debug(
                    "Kafka publishing is disabled. Skipping loan application event. Application ID: {}",
                    event.loanApplicationId()
            );
            return;
        }

        String key = event.loanApplicationId().toString();

        try {
            kafkaTemplate.send(TOPIC, key, event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error(
                                "Failed to publish loan application event. Application ID: {}",
                                event.loanApplicationId(),
                                exception
                        );
                    } else {
                        log.info(
                                "Loan application event published successfully. Application ID: {}, Topic: {}, Partition: {}",
                                event.loanApplicationId(),
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition()
                        );
                    }
                });
        } catch (RuntimeException exception) {
            log.error("Kafka publish failed; loan application submission will continue. Application ID: {}",
                    event.loanApplicationId(), exception);
        }
    }
}