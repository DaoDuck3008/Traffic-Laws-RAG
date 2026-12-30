package com.example.tlrag.infrastructure.adapter.inbound.web.controller;

import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.pagination.PageResult;
import com.example.tlrag.application.port.inbound.ProductUseCase;
import com.example.tlrag.application.port.inbound.command.CreateProductCommand;
import com.example.tlrag.application.port.inbound.command.UpdateProductCommand;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.request.CreateProductRequest;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.response.ProductResponse;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.request.UpdateProductRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductUseCase productUseCase;

    @PostMapping
    ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        var product = productUseCase.create(
                new CreateProductCommand(request.sku(), request.name(), request.price()));
        return ResponseEntity.created(URI.create("/api/v1/products/" + product.id()))
                .body(ProductResponse.from(product));
    }

    @PutMapping("/{id}")
    ProductResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
        return ProductResponse.from(productUseCase.update(
                new UpdateProductCommand(id, request.name(), request.price(), request.version())));
    }

    @GetMapping("/{id}")
    ProductResponse getById(@PathVariable UUID id) {
        return ProductResponse.from(productUseCase.getById(id));
    }

    @GetMapping
    PageResult<ProductResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return productUseCase.getAll(new PageQuery(page, size)).map(ProductResponse::from);
    }
}
