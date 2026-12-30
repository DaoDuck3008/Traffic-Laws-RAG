package com.example.tlrag.application.service;

import com.example.tlrag.application.exception.ResourceConflictException;
import com.example.tlrag.application.exception.ResourceNotFoundException;
import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.pagination.PageResult;
import com.example.tlrag.application.port.inbound.ProductUseCase;
import com.example.tlrag.application.port.inbound.command.CreateProductCommand;
import com.example.tlrag.application.port.inbound.command.UpdateProductCommand;
import com.example.tlrag.application.port.outbound.ProductRepositoryPort;
import com.example.tlrag.domain.exception.ProductErrorCode;
import com.example.tlrag.domain.model.Product;
import com.github.f4b6a3.uuid.UuidCreator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class ProductService implements ProductUseCase {

    private final ProductRepositoryPort repository;
    private final Clock clock;

    public ProductService(ProductRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Product create(CreateProductCommand command) {
        return repository.save(Product.create(
                UuidCreator.getTimeOrderedEpoch(), command.sku(), command.name(), command.price(), now()));
    }

    @Override
    @Transactional
    public Product update(UpdateProductCommand command) {
        Product current = getById(command.id());
        if (current.version() != command.version()) {
            throw new ResourceConflictException(ProductErrorCode.PRODUCT_VERSION_CONFLICT,
                    "Product was modified by another request");
        }
        return repository.save(current.change(command.name(), command.price(), now()));
    }

    @Override
    @Transactional(readOnly = true)
    public Product getById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(
                ProductErrorCode.PRODUCT_NOT_FOUND, "Product %s not found".formatted(id)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Product> getAll(PageQuery query) {
        return repository.findAll(query);
    }

    /** Cắt về micro giây cho khớp độ chính xác của cột TIMESTAMP(6). */
    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
