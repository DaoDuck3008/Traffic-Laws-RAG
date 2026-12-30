package com.example.app.infrastructure.adapter.outbound.cache.redis;

import com.example.app.application.port.outbound.ProductRepositoryPort;
import com.example.app.domain.model.Product;
import com.example.app.infrastructure.adapter.outbound.cache.AbstractProductCacheAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Cache dùng chung cho mọi instance. Redis lỗi thì chỉ ghi log rồi đọc từ DB,
 * không làm hỏng request.
 */
@Slf4j
@Component
@Primary
@ConditionalOnProperty(name = "app.cache.type", havingValue = "redis")
class ProductRedisCacheAdapter extends AbstractProductCacheAdapter {

    /**
     * Đổi v1 thành v2 khi cấu trúc Product thay đổi, để không đọc nhầm dữ liệu cũ.
     */
    private static final String KEY_PREFIX = "product:v1:";

    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;
    private final Duration ttl;

    ProductRedisCacheAdapter(ProductRepositoryPort delegate, StringRedisTemplate redis, JsonMapper jsonMapper,
            @Value("${app.cache.ttl}") Duration ttl) {
        super(delegate);
        this.redis = redis;
        this.jsonMapper = jsonMapper;
        this.ttl = ttl;
    }

    @Override
    protected Optional<Product> read(UUID id) {
        try {
            String json = redis.opsForValue().get(KEY_PREFIX + id);
            return json == null ? Optional.empty() : Optional.of(jsonMapper.readValue(json, Product.class));
        } catch (DataAccessException | JacksonException e) {
            log.warn("Redis read failed for product {}: {}", id, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    protected void write(Product product) {
        try {
            redis.opsForValue().set(KEY_PREFIX + product.id(), jsonMapper.writeValueAsString(product), ttl);
        } catch (DataAccessException | JacksonException e) {
            log.warn("Redis write failed for product {}: {}", product.id(), e.getMessage());
        }
    }

    @Override
    protected void evict(UUID id) {
        try {
            redis.delete(KEY_PREFIX + id);
        } catch (DataAccessException e) {
            log.warn("Redis evict failed for product {}, stale until TTL: {}", id, e.getMessage());
        }
    }
}
