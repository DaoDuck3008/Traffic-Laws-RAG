package com.example.app.infrastructure.adapter.outbound.kafka;

import com.example.app.application.context.RequestContext;
import com.example.app.application.context.RequestContextHolder;
import com.example.app.application.event.ProductEvent;
import com.example.app.application.port.outbound.ProductEventPublisherPort;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

/**
 * Mục đích: gửi ProductEvent lên Kafka sau khi transaction commit.
 *
 * <ul>
 * <li>Rollback thì không gửi.</li>
 * <li>Kafka lỗi thì chỉ ghi log, vì dữ liệu đã commit rồi. Event đó coi như
 * mất.</li>
 * <li>Key là productId, để các event của cùng sản phẩm giữ đúng thứ tự.</li>
 * </ul>
 */
@Slf4j
@Component
class ProductKafkaProducer implements ProductEventPublisherPort {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final String topic;

    ProductKafkaProducer(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper,
            @Value("${app.kafka.product-topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.topic = topic;
    }

    @Override
    public void publish(ProductEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            send(event);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                send(event);
            }
        });
    }

    private void send(ProductEvent event) {
        try {
            var message = new ProducerRecord<>(topic, event.productId().toString(),
                    jsonMapper.writeValueAsString(event));
            RequestContextHolder.get().map(RequestContext::requestId).ifPresent(id -> message.headers()
                    .add("X-Request-Id", id.getBytes(StandardCharsets.UTF_8)));
            kafkaTemplate.send(message).whenComplete((result, error) -> {
                if (error != null) {
                    logLost(event, error);
                }
            });
        } catch (RuntimeException e) {
            logLost(event, e);
        }
    }

    private static void logLost(ProductEvent event, Throwable error) {
        log.error("Event lost: {} {} for product {}", event.type(), event.eventId(), event.productId(), error);
    }
}
