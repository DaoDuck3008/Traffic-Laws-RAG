package com.example.app.application.port.outbound;

import com.example.app.application.pagination.PageQuery;
import com.example.app.application.pagination.PageResult;
import com.example.app.domain.model.Product;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {

    Product save(Product product);

    Optional<Product> findById(UUID id);

    PageResult<Product> findAll(PageQuery query);
}
