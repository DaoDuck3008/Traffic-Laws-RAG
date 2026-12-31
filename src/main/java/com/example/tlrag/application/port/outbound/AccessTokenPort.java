package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.AppUser;

import java.time.Duration;

public interface AccessTokenPort {

    String issue(AppUser user, Duration lifetime);
}
