package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.RefreshToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepositoryPort {

    /** Khóa dòng tìm được đến hết giao dịch, để một token không bị đổi hai lần cùng lúc. */
    Optional<RefreshToken> findByHashForUpdate(String tokenHash);

    void save(RefreshToken token);

    void revokeFamily(UUID familyId, Instant now);

    void revokeAllOfUser(UUID userId, Instant now);
}
