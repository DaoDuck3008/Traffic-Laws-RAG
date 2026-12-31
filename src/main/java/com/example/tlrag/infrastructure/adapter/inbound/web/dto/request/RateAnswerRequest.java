package com.example.tlrag.infrastructure.adapter.inbound.web.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RateAnswerRequest(@NotNull Boolean correct, @Size(max = 500) String note) {
}
