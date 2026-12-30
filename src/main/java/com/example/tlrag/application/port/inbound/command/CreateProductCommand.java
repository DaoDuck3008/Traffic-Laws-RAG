package com.example.tlrag.application.port.inbound.command;

import java.math.BigDecimal;

public record CreateProductCommand(String sku, String name, BigDecimal price) {
}
