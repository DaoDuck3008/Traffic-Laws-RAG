package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.AppUser;

import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {

    Optional<AppUser> findById(UUID id);

    Optional<AppUser> findByUsername(String username);

    void save(AppUser user);
}
