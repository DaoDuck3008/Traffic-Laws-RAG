package com.example.tlrag.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public record AppUser(UUID id, String username, String passwordHash, boolean enabled, int failedLogins,
        Instant lockedUntil, Instant createdAt) {

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK = Duration.ofMinutes(5);

    public boolean lockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** Sai đủ số lần thì khóa một lúc, để không dò mật khẩu bằng máy được. */
    public AppUser loginFailed(Instant now) {
        return failedLogins + 1 < MAX_FAILURES
                ? new AppUser(id, username, passwordHash, enabled, failedLogins + 1, null, createdAt)
                : new AppUser(id, username, passwordHash, enabled, 0, now.plus(LOCK), createdAt);
    }

    public AppUser loginSucceeded() {
        return new AppUser(id, username, passwordHash, enabled, 0, null, createdAt);
    }

    public AppUser withPassword(String newHash) {
        return new AppUser(id, username, newHash, enabled, 0, null, createdAt);
    }
}
