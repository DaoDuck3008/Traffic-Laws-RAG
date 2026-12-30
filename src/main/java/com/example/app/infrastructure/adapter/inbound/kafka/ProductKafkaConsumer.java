package com.example.app.infrastructure.adapter.inbound.kafka;

import com.example.app.application.event.ProductEvent;
import com.example.app.application.port.inbound.ProductEventUseCase;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

/**
 * Mục đích: nhận ProductEvent từ Kafka rồi chuyển cho use case.
 *
 * <ul>
 * <li>Mặc định tắt (app.kafka.consumer.enabled), để app chạy được khi chưa có
 * Kafka.</li>
 * <li>Lỗi thì cứ ném ra: KafkaConsumerConfig lo retry và dead-letter
 * topic.</li>
 * <li>Lấy lại request id từ header để log nối được với request ban đầu.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
class ProductKafkaConsumer {

    /** Trùng với khóa trong logging.pattern.correlation. */
    private static final String MDC_REQUEST_ID = "requestId";

    private final ProductEventUseCase productEventUseCase;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "${app.kafka.product-topic}", autoStartup = "${app.kafka.consumer.enabled}")
    void onMessage(ConsumerRecord<String, String> message) {
        var requestId = message.headers().lastHeader("X-Request-Id");
        if (requestId != null) {
            MDC.put(MDC_REQUEST_ID, new String(requestId.value(), StandardCharsets.UTF_8));
        }
        try {
            productEventUseCase.handle(jsonMapper.readValue(message.value(), ProductEvent.class));
        } finally {
            MDC.remove(MDC_REQUEST_ID);
        }
    }
}
