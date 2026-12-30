package com.example.app.infrastructure.adapter.outbound.mysql.jdbc;

import com.example.app.application.exception.ResourceConflictException;
import com.example.app.application.pagination.PageQuery;
import com.example.app.application.pagination.PageResult;
import com.example.app.application.port.outbound.ProductRepositoryPort;
import com.example.app.domain.exception.ProductErrorCode;
import com.example.app.domain.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.nio.ByteBuffer;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "jdbc")
@RequiredArgsConstructor
class ProductJdbcRepositoryAdapter implements ProductRepositoryPort {

    private static final String SELECT = "SELECT id, sku, name, price, version, created_at, updated_at FROM product ";

    private final JdbcClient jdbcClient;

    @Override
    public Product save(Product product) {
        return product.version() == null ? insert(product) : update(product);
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return jdbcClient.sql(SELECT + "WHERE id = :id")
                .param("id", toBytes(id))
                .query(ProductJdbcRepositoryAdapter::mapRow)
                .optional();
    }

    @Override
    public PageResult<Product> findAll(PageQuery query) {
        // id là UUIDv7 nên sắp theo id giảm dần cũng là mới nhất trước
        var items = jdbcClient.sql(SELECT + "ORDER BY id DESC LIMIT :limit OFFSET :offset")
                .param("limit", query.size())
                .param("offset", (long) query.page() * query.size())
                .query(ProductJdbcRepositoryAdapter::mapRow)
                .list();
        long total = jdbcClient.sql("SELECT COUNT(*) FROM product").query(Long.class).single();
        return new PageResult<>(items, query.page(), query.size(), total);
    }

    private Product insert(Product product) {
        try {
            jdbcClient.sql("""
                    INSERT INTO product (id, sku, name, price, version, created_at, updated_at)
                    VALUES (:id, :sku, :name, :price, 0, :createdAt, :updatedAt)
                    """)
                    .param("id", toBytes(product.id()))
                    .param("sku", product.sku())
                    .param("name", product.name())
                    .param("price", product.price())
                    .param("createdAt", toUtc(product.createdAt()))
                    .param("updatedAt", toUtc(product.updatedAt()))
                    .update();
        } catch (DuplicateKeyException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("uk_product_sku")) {
                throw new ResourceConflictException(ProductErrorCode.PRODUCT_SKU_EXISTS,
                        "SKU %s already exists".formatted(product.sku()));
            }
            throw e;
        }
        return withVersion(product, 0);
    }

    /**
     * Điều kiện version trong WHERE là optimistic locking: 0 dòng bị sửa nghĩa là
     * có người sửa trước.
     */
    private Product update(Product product) {
        int updated = jdbcClient.sql("""
                UPDATE product SET name = :name, price = :price, updated_at = :updatedAt,
                                   version = version + 1
                WHERE id = :id AND version = :version
                """)
                .param("name", product.name())
                .param("price", product.price())
                .param("updatedAt", toUtc(product.updatedAt()))
                .param("id", toBytes(product.id()))
                .param("version", product.version())
                .update();
        if (updated == 0) {
            throw new ResourceConflictException(ProductErrorCode.PRODUCT_VERSION_CONFLICT,
                    "Product was modified by another request");
        }
        return withVersion(product, product.version() + 1);
    }

    private static Product mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Product(
                toUuid(rs.getBytes("id")),
                rs.getString("sku"),
                rs.getString("name"),
                rs.getBigDecimal("price"),
                rs.getLong("version"),
                rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));
    }

    private static Product withVersion(Product p, long version) {
        return new Product(p.id(), p.sku(), p.name(), p.price(), version, p.createdAt(), p.updatedAt());
    }

    /**
     * Luôn ghi theo UTC, giống Hibernate, để không phụ thuộc múi giờ của máy chạy
     * app.
     */
    private static LocalDateTime toUtc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static byte[] toBytes(UUID id) {
        return ByteBuffer.allocate(16)
                .putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }

    private static UUID toUuid(byte[] bytes) {
        var buffer = ByteBuffer.wrap(bytes);
        return new UUID(buffer.getLong(), buffer.getLong());
    }
}
