package com.example.app.application.port.outbound;

import com.example.app.application.event.ProductEvent;

/** Mẫu: chưa service nào gọi. Tiêm vào service và gọi publish() khi cần. */
public interface ProductEventPublisherPort {

    void publish(ProductEvent event);
}
