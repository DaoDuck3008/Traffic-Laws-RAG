package com.example.tlrag.domain.model;

import java.time.Instant;
import java.util.UUID;

public record RefreshToken(UUID id, UUID userId, UUID familyId, String tokenHash, Instant expiresAt,
        Instant usedAt, Instant revokedAt, Instant createdAt) {

    public boolean activeAt(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }

    public RefreshToken usedNow(Instant now) {
        return new RefreshToken(id, userId, familyId, tokenHash, expiresAt, now, revokedAt, createdAt);
    }
}
