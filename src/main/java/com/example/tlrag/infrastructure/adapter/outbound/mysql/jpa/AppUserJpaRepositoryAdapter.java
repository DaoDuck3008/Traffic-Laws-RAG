package com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa;

import com.example.tlrag.application.port.outbound.UserRepositoryPort;
import com.example.tlrag.domain.model.AppUser;
import com.example.tlrag.infrastructure.adapter.outbound.mysql.jpa.entity.AppUserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class AppUserJpaRepositoryAdapter implements UserRepositoryPort {

    private final AppUserJpaRepository repository;

    @Override
    public Optional<AppUser> findById(UUID id) {
        return repository.findById(id).map(AppUserJpaRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return repository.findByUsername(username).map(AppUserJpaRepositoryAdapter::toDomain);
    }

    @Override
    public void save(AppUser user) {
        var entity = new AppUserEntity();
        entity.setId(user.id());
        entity.setUsername(user.username());
        entity.setPasswordHash(user.passwordHash());
        entity.setEnabled(user.enabled());
        entity.setFailedLogins(user.failedLogins());
        entity.setLockedUntil(user.lockedUntil());
        entity.setCreatedAt(user.createdAt());
        repository.save(entity);
    }

    private static AppUser toDomain(AppUserEntity entity) {
        return new AppUser(entity.getId(), entity.getUsername(), entity.getPasswordHash(), entity.isEnabled(),
                entity.getFailedLogins(), entity.getLockedUntil(), entity.getCreatedAt());
    }
}
