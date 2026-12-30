package com.example.app.infrastructure.adapter.outbound.mysql.jpa;

import com.example.app.application.exception.ResourceConflictException;
import com.example.app.application.pagination.PageQuery;
import com.example.app.application.pagination.PageResult;
import com.example.app.application.port.outbound.ProductRepositoryPort;
import com.example.app.domain.exception.ProductErrorCode;
import com.example.app.domain.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "jpa", matchIfMissing = true)
@RequiredArgsConstructor
class ProductJpaRepositoryAdapter implements ProductRepositoryPort {

    private final ProductJpaRepository repository;
    private final ProductMapper mapper;

    @Override
    public Product save(Product product) {
        try {
            // flush ngay để lỗi ràng buộc xuất hiện tại đây và version trả về là mới nhất
            return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(product)));
        } catch (OptimisticLockingFailureException e) {
            throw new ResourceConflictException(ProductErrorCode.PRODUCT_VERSION_CONFLICT,
                    "Product was modified by another request");
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("uk_product_sku")) {
                throw new ResourceConflictException(ProductErrorCode.PRODUCT_SKU_EXISTS,
                        "SKU %s already exists".formatted(product.sku()));
            }
            throw e;
        }
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public PageResult<Product> findAll(PageQuery query) {
        // id là UUIDv7 nên sắp theo id giảm dần cũng là mới nhất trước
        var page = repository.findAll(PageRequest.of(query.page(), query.size(), Sort.by("id").descending()));
        return new PageResult<>(page.map(mapper::toDomain).getContent(),
                query.page(), query.size(), page.getTotalElements());
    }
}
