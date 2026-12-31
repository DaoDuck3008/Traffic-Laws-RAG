package com.example.tlrag.infrastructure.adapter.inbound.web.dto.response;

/** Refresh token không có ở đây: nó chỉ đi trong cookie HttpOnly. */
public record AuthResponse(String username, String accessToken, long expiresInSeconds) {
}
