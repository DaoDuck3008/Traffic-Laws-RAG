package com.example.tlrag.application;

import com.example.tlrag.application.exception.ResourceConflictException;
import com.example.tlrag.application.port.inbound.command.UpdateProductCommand;
import com.example.tlrag.application.port.outbound.ProductRepositoryPort;
import com.example.tlrag.application.service.ProductService;
import com.example.tlrag.domain.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceTest {

    private final ProductRepositoryPort repository = mock(ProductRepositoryPort.class);
    private final ProductService service = new ProductService(repository, Clock.systemUTC());

    @Test
    void rejects_update_based_on_stale_version() {
        UUID id = UUID.randomUUID();
        var stored = new Product(id, "SKU-1", "Old", BigDecimal.ONE, 3L, Instant.now(), Instant.now());
        when(repository.findById(id)).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.update(new UpdateProductCommand(id, "New", BigDecimal.TEN, 2)))
                .isInstanceOf(ResourceConflictException.class);
        verify(repository, never()).save(any());
    }
}
