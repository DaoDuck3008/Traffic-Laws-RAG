package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.application.port.outbound.RefreshTokenRepositoryPort;
import com.example.tlrag.domain.model.RefreshToken;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.RefreshTokenEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class RefreshTokenJpaRepositoryAdapter implements RefreshTokenRepositoryPort {

    private final RefreshTokenJpaRepository repository;

    @Override
    public Optional<RefreshToken> findByHashForUpdate(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(entity -> new RefreshToken(entity.getId(),
                entity.getUserId(), entity.getFamilyId(), entity.getTokenHash(), entity.getExpiresAt(),
                entity.getUsedAt(), entity.getRevokedAt(), entity.getCreatedAt()));
    }

    @Override
    public void save(RefreshToken token) {
        var entity = new RefreshTokenEntity();
        entity.setId(token.id());
        entity.setUserId(token.userId());
        entity.setFamilyId(token.familyId());
        entity.setTokenHash(token.tokenHash());
        entity.setExpiresAt(token.expiresAt());
        entity.setUsedAt(token.usedAt());
        entity.setRevokedAt(token.revokedAt());
        entity.setCreatedAt(token.createdAt());
        repository.save(entity);
    }

    @Override
    public void revokeFamily(UUID familyId, Instant now) {
        repository.revokeFamily(familyId, now);
    }

    @Override
    public void revokeAllOfUser(UUID userId, Instant now) {
        repository.revokeAllOfUser(userId, now);
    }
}
