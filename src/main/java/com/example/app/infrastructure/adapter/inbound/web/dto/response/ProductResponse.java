package com.example.app.infrastructure.adapter.inbound.web.dto.response;

import com.example.app.domain.model.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id, String sku, String name, BigDecimal price, Long version, Instant createdAt, Instant updatedAt) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.id(), product.sku(), product.name(), product.price(),
                product.version(), product.createdAt(), product.updatedAt());
    }
}
