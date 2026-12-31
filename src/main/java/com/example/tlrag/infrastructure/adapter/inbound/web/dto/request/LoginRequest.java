package com.example.tlrag.infrastructure.adapter.inbound.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 100) String password) {

    // record mặc định in cả mật khẩu ra log
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
