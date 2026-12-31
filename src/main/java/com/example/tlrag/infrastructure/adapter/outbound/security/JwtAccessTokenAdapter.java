package com.example.tlrag.infrastructure.adapter.outbound.security;

import com.example.tlrag.application.port.outbound.AccessTokenPort;
import com.example.tlrag.domain.model.AppUser;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

import javax.crypto.spec.SecretKeySpec;

/** Ký bằng cùng secret mà SecurityConfig dùng để kiểm tra. */
@Component
class JwtAccessTokenAdapter implements AccessTokenPort {

    private final JwtEncoder encoder;
    private final Clock clock;

    JwtAccessTokenAdapter(@Value("${app.security.jwt.secret}") String secret, Clock clock) {
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        this.clock = clock;
    }

    @Override
    public String issue(AppUser user, Duration lifetime) {
        var now = clock.instant();
        var claims = JwtClaimsSet.builder()
                .subject(user.id().toString())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
