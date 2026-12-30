package com.example.tlrag;

import com.example.tlrag.application.port.outbound.ProductRepositoryPort;
import com.example.tlrag.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductCaffeineCacheTest extends AbstractIntegrationTest {

    @Autowired
    ProductRepositoryPort repository;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void caches_on_read_and_evicts_on_save() {
        var id = UUID.randomUUID();
        var time = Instant.parse("2026-01-02T03:04:05.123456Z");
        Product saved = repository.save(Product.create(id, "SKU-" + id, "Pen", new BigDecimal("2.50"), time));
        assertThat(repository.findById(id)).contains(saved);

        // sửa thẳng trong DB: vẫn đọc ra bản cũ nghĩa là dữ liệu đến từ cache
        jdbcClient.sql("UPDATE product SET name = 'Changed' WHERE sku = :sku").param("sku", saved.sku()).update();
        assertThat(repository.findById(id)).contains(saved);

        repository.save(saved.change("Pencil", BigDecimal.TEN, time));
        assertThat(repository.findById(id).orElseThrow().name()).isEqualTo("Pencil");
    }
}
