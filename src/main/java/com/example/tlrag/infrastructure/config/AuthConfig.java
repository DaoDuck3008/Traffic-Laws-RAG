package com.example.tlrag.infrastructure.config;

import com.example.tlrag.domain.model.TokenLifetimes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
class AuthConfig {

    @Bean
    TokenLifetimes tokenLifetimes(@Value("${app.auth.access-token-lifetime}") Duration access,
            @Value("${app.auth.refresh-token-lifetime}") Duration refresh) {
        return new TokenLifetimes(access, refresh);
    }
}
