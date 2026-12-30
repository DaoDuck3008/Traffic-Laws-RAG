package com.example.app.application.event;

import com.example.app.domain.model.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** eventId để tra log, và để nhận ra event trùng nếu nghiệp vụ cần. */
public record ProductEvent(
        UUID eventId,
        Type type,
        UUID productId,
        String sku,
        String name,
        BigDecimal price,
        Instant occurredAt) {

    public enum Type {
        CREATED, UPDATED
    }

    public static ProductEvent created(Product product) {
        return of(Type.CREATED, product);
    }

    public static ProductEvent updated(Product product) {
        return of(Type.UPDATED, product);
    }

    private static ProductEvent of(Type type, Product product) {
        return new ProductEvent(UUID.randomUUID(), type, product.id(), product.sku(), product.name(),
                product.price(), product.updatedAt());
    }
}
