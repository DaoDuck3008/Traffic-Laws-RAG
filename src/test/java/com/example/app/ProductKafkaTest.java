package com.example.app;

import com.example.app.application.event.ProductEvent;
import com.example.app.application.port.inbound.ProductEventUseCase;
import com.example.app.application.port.outbound.ProductEventPublisherPort;
import com.example.app.domain.model.Product;
import org.apache.kafka.clients.consumer.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.kafka.KafkaContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@TestPropertySource(properties = "app.kafka.consumer.enabled=true")
class ProductKafkaTest extends AbstractIntegrationTest {

    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

    static {
        KAFKA.start();
    }

    @Autowired
    ProductEventPublisherPort publisher;

    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    @MockitoSpyBean
    ProductEventUseCase productEventUseCase;

    @Test
    void published_event_reaches_the_consumer() {
        var event = ProductEvent.created(
                Product.create(UUID.randomUUID(), "SKU-1", "Pen", BigDecimal.ONE, Instant.now()));

        publisher.publish(event);

        verify(productEventUseCase, timeout(30_000)).handle(event);
    }

    @Test
    void malformed_message_goes_to_dead_letter_topic() {
        kafkaTemplate.send("product-events", "not json");

        try (Consumer<String, String> consumer = consumerFactory.createConsumer("dead-letter-test", "")) {
            consumer.subscribe(List.of("product-events-dlt"));
            Instant end = Instant.now().plusSeconds(30);
            var messages = consumer.poll(Duration.ofSeconds(1));
            while (messages.isEmpty() && Instant.now().isBefore(end)) {
                messages = consumer.poll(Duration.ofSeconds(1));
            }
            assertThat(messages).extracting(message -> message.value()).containsExactly("not json");
        }
    }
}
