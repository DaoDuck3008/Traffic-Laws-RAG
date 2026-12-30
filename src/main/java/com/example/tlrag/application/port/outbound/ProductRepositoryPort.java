package com.example.tlrag.application.port.outbound;

import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.pagination.PageResult;
import com.example.tlrag.domain.model.Product;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {

    Product save(Product product);

    Optional<Product> findById(UUID id);

    PageResult<Product> findAll(PageQuery query);
}
