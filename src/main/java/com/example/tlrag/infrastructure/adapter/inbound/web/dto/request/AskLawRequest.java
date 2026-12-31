package com.example.tlrag.infrastructure.adapter.inbound.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AskLawRequest(@NotBlank @Size(max = 500) String question, @Size(max = 50) String subject) {
}
