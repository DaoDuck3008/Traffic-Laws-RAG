package com.example.app.application.port.inbound;

import com.example.app.application.pagination.PageQuery;
import com.example.app.application.pagination.PageResult;
import com.example.app.application.port.inbound.command.CreateProductCommand;
import com.example.app.application.port.inbound.command.UpdateProductCommand;
import com.example.app.domain.model.Product;

import java.util.UUID;

public interface ProductUseCase {

    Product create(CreateProductCommand command);

    Product update(UpdateProductCommand command);

    Product getById(UUID id);

    PageResult<Product> getAll(PageQuery query);
}
