package com.example.app.application.port.inbound;

import com.example.app.application.event.ProductEvent;

public interface ProductEventUseCase {

    void handle(ProductEvent event);
}
