package com.example.tlrag.infrastructure.adapter.inbound.web.controller;

import com.example.tlrag.application.port.inbound.AuthUseCase;
import com.example.tlrag.domain.exception.AuthErrorCode;
import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.request.LoginRequest;
import com.example.tlrag.infrastructure.adapter.inbound.web.dto.response.AuthResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping(AuthController.PATH)
public class AuthController {

    static final String PATH = "/api/v1/auth";
    private static final String COOKIE = "tlrag_refresh";

    private final AuthUseCase auth;
    private final boolean secureCookie;

    public AuthController(AuthUseCase auth, @Value("${app.auth.secure-cookie}") boolean secureCookie) {
        this.auth = auth;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/login")
    ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return respond(auth.login(request.username(), request.password()));
    }

    @PostMapping("/refresh")
    ResponseEntity<AuthResponse> refresh(@CookieValue(name = COOKIE, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new DomainException(AuthErrorCode.SESSION_EXPIRED, "Chưa đăng nhập");
        }
        return respond(auth.refresh(refreshToken));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = COOKIE, required = false) String refreshToken) {
        if (refreshToken != null) {
            auth.logout(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    private ResponseEntity<AuthResponse> respond(AuthUseCase.Tokens tokens) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(tokens.refreshToken(), tokens.refreshLifetime()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new AuthResponse(tokens.username(), tokens.accessToken(), tokens.accessLifetime().toSeconds()));
    }

    // HttpOnly: JavaScript không đọc được. SameSite=Strict: trang khác không gửi kèm được, nên
    // không cần CSRF token. Path: chỉ gửi tới ba API đăng nhập, không đi theo mọi request
    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
