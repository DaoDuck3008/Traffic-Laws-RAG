package com.example.tlrag.infrastructure.adapter.outbound.cache.caffeine;

import com.example.tlrag.application.port.outbound.ProductRepositoryPort;
import com.example.tlrag.domain.model.Product;
import com.example.tlrag.infrastructure.adapter.outbound.cache.AbstractProductCacheAdapter;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Cache trong bộ nhớ của từng instance. Chạy nhiều instance thì nên dùng Redis,
 * vì các instance không báo nhau.
 */
@Component
@Primary
class ProductCaffeineCacheAdapter extends AbstractProductCacheAdapter {

    private final Cache<UUID, Product> cache;

    ProductCaffeineCacheAdapter(ProductRepositoryPort delegate,
            @Value("${app.cache.ttl}") Duration ttl,
            @Value("${app.cache.max-size}") long maxSize) {
        super(delegate);
        this.cache = Caffeine.newBuilder().expireAfterWrite(ttl).maximumSize(maxSize).build();
    }

    @Override
    protected Optional<Product> read(UUID id) {
        return Optional.ofNullable(cache.getIfPresent(id));
    }

    @Override
    protected void write(Product product) {
        cache.put(product.id(), product);
    }

    @Override
    protected void evict(UUID id) {
        cache.invalidate(id);
    }
}
