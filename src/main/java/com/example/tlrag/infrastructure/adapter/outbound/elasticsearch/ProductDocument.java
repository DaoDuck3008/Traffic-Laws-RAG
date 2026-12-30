package com.example.tlrag.infrastructure.adapter.outbound.elasticsearch;

import com.example.tlrag.domain.model.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Cấu trúc lưu trong Elasticsearch, tách khỏi Product để đổi bên này không ảnh
 * hưởng bên kia.
 */
record ProductDocument(
        String id,
        String sku,
        String name,
        BigDecimal price,
        long version,
        Instant createdAt,
        Instant updatedAt) {

    static ProductDocument from(Product product) {
        return new ProductDocument(product.id().toString(), product.sku(), product.name(), product.price(),
                product.version(), product.createdAt(), product.updatedAt());
    }

    Product toDomain() {
        return new Product(UUID.fromString(id), sku, name, price, version, createdAt, updatedAt);
    }
}
