package com.example.tlrag.infrastructure.adapter.outbound.security;

import com.example.tlrag.application.port.outbound.PasswordHasherPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class BcryptPasswordAdapter implements PasswordHasherPort {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    // so với bản băm giả khi không có tài khoản, để thời gian trả lời không để lộ tên nào có thật
    private final String absent = encoder.encode("khong-co-tai-khoan");

    @Override
    public String hash(String password) {
        return encoder.encode(password);
    }

    @Override
    public boolean matches(String password, String hash) {
        return encoder.matches(password, hash == null ? absent : hash) && hash != null;
    }
}
