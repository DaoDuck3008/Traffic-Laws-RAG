package com.example.tlrag.application.port.inbound.command;

import java.math.BigDecimal;
import java.util.UUID;

/** version là phiên bản client đã đọc, dùng cho optimistic locking. */
public record UpdateProductCommand(UUID id, String name, BigDecimal price, long version) {
}
