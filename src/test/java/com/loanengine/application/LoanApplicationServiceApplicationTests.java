package com.loanengine.application;

import com.loanengine.application.event.LoanApplicationEventProducer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.mockito.Mockito;

@SpringBootTest
@Import(LoanApplicationServiceApplicationTests.KafkaTestConfiguration.class)
class LoanApplicationServiceApplicationTests {

	@MockitoBean
	private LoanApplicationEventProducer loanApplicationEventProducer;

	@Test
	void contextLoads() {
	}

	@TestConfiguration
	static class KafkaTestConfiguration {

		@Bean
		ConsumerFactory<Object, Object> testConsumerFactory() {
			@SuppressWarnings("unchecked")
			ConsumerFactory<Object, Object> consumerFactory =
					(ConsumerFactory<Object, Object>)
							Mockito.mock(ConsumerFactory.class);

			return consumerFactory;
		}

		@Bean(name = "kafkaListenerContainerFactory")
		ConcurrentKafkaListenerContainerFactory<Object, Object>
		kafkaListenerContainerFactory(
				ConsumerFactory<Object, Object> testConsumerFactory) {

			ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
					new ConcurrentKafkaListenerContainerFactory<>();

			factory.setConsumerFactory(testConsumerFactory);
			factory.setAutoStartup(false);

			return factory;
		}
	}
}