package com.example.app;

import com.example.app.application.port.outbound.ProductRepositoryPort;
import com.example.app.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "app.cache.type=redis")
class ProductRedisCacheTest extends AbstractIntegrationTest {

    @Autowired
    ProductRepositoryPort repository;

    @Autowired
    StringRedisTemplate redis;

    @Test
    void caches_on_read_and_evicts_on_save() {
        var id = UUID.randomUUID();
        var time = Instant.parse("2026-01-02T03:04:05.123456Z");
        Product saved = repository.save(Product.create(id, "SKU-" + id, "Pen", new BigDecimal("2.50"), time));

        assertThat(repository.findById(id)).contains(saved);
        assertThat(redis.hasKey("product:v1:" + id)).isTrue();
        assertThat(repository.findById(id)).contains(saved);

        repository.save(saved.change("Pencil", BigDecimal.TEN, time));
        assertThat(redis.hasKey("product:v1:" + id)).isFalse();
    }
}
