package com.example.tlrag.application.port.inbound;

import java.time.Duration;

public interface AuthUseCase {

    Tokens login(String username, String password);

    /** Đổi refresh token lấy cặp token mới, token cũ không dùng được nữa. */
    Tokens refresh(String refreshToken);

    /** Token không còn hợp lệ thì bỏ qua: người dùng muốn thoát thì luôn thoát được. */
    void logout(String refreshToken);

    record Tokens(String username, String accessToken, Duration accessLifetime, String refreshToken,
            Duration refreshLifetime) {
    }
}
