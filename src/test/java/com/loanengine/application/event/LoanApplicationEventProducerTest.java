package com.loanengine.application.event;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.*;

class LoanApplicationEventProducerTest {

    @Test
    void shouldNotAttemptKafkaSendWhenPublishingDisabled() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, LoanApplicationSubmittedEvent> kafkaTemplate =
                mock(KafkaTemplate.class);

        LoanApplicationEventProducer producer =
                new LoanApplicationEventProducer(kafkaTemplate);

        ReflectionTestUtils.setField(producer, "kafkaEnabled", false);

        LoanApplicationSubmittedEvent event =
                new LoanApplicationSubmittedEvent(
                        UUID.randomUUID(),
                        100L,
                        1L,
                        new BigDecimal("500000.00"),
                        "HOME",
                        LocalDateTime.now()
                );

        producer.publishLoanApplicationSubmitted(event);

        verifyNoInteractions(kafkaTemplate);
    }
}
