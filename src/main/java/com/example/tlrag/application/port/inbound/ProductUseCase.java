package com.example.tlrag.application.port.inbound;

import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.pagination.PageResult;
import com.example.tlrag.application.port.inbound.command.CreateProductCommand;
import com.example.tlrag.application.port.inbound.command.UpdateProductCommand;
import com.example.tlrag.domain.model.Product;

import java.util.UUID;

public interface ProductUseCase {

    Product create(CreateProductCommand command);

    Product update(UpdateProductCommand command);

    Product getById(UUID id);

    PageResult<Product> getAll(PageQuery query);
}
