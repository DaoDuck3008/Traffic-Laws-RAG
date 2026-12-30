package com.example.tlrag.domain.model;

import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.exception.ProductErrorCode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** version = null nghĩa là sản phẩm chưa được lưu. */
public record Product(
        UUID id,
        String sku,
        String name,
        BigDecimal price,
        Long version,
        Instant createdAt,
        Instant updatedAt) {

    public Product {
        require(id != null, "id is required");
        require(sku != null && !sku.isBlank(), "sku is required");
        require(name != null && !name.isBlank(), "name is required");
        require(price != null && price.signum() >= 0, "price must not be negative");
    }

    public static Product create(UUID id, String sku, String name, BigDecimal price, Instant now) {
        return new Product(id, sku, name, price, null, now, now);
    }

    public Product change(String newName, BigDecimal newPrice, Instant now) {
        return new Product(id, sku, newName, newPrice, version, createdAt, now);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new DomainException(ProductErrorCode.PRODUCT_INVALID, message);
        }
    }
}
