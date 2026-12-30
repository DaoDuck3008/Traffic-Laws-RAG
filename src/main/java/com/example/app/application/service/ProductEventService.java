package com.example.app.application.service;

import com.example.app.application.event.ProductEvent;
import com.example.app.application.port.inbound.ProductEventUseCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Mẫu: chỉ ghi log. Thay bằng nghiệp vụ thật.
 *
 * Kafka có thể giao cùng một event nhiều lần, nên nghiệp vụ phải chạy lại được
 * mà không sai kết quả.
 */
@Slf4j
@Service
public class ProductEventService implements ProductEventUseCase {

    @Override
    public void handle(ProductEvent event) {
        log.info("Handle {} {} for product {}", event.type(), event.eventId(), event.productId());
    }
}
