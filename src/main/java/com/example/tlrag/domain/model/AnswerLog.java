package com.example.tlrag.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AnswerLog(UUID id, String userId, String question, LawAnswer answer, List<LawDetail> retrieved,
        int durationMs, Instant createdAt) {
}
