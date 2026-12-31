package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.UserAccountUseCase;
import com.example.tlrag.application.port.outbound.PasswordHasherPort;
import com.example.tlrag.application.port.outbound.RefreshTokenRepositoryPort;
import com.example.tlrag.application.port.outbound.UserRepositoryPort;
import com.example.tlrag.domain.exception.AuthErrorCode;
import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.model.AppUser;
import com.github.f4b6a3.uuid.UuidCreator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserAccountService implements UserAccountUseCase {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,50}");
    private static final int MIN_PASSWORD = 8;
    // BCrypt chỉ dùng 72 byte đầu
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepositoryPort users;
    private final RefreshTokenRepositoryPort refreshTokens;
    private final PasswordHasherPort passwords;
    private final Clock clock;

    @Override
    @Transactional
    public boolean createOrResetPassword(String username, String password) {
        var name = username.strip().toLowerCase(Locale.ROOT);
        if (!USERNAME.matcher(name).matches()) {
            throw new DomainException(AuthErrorCode.USER_INVALID,
                    "Tên đăng nhập gồm 3 đến 50 ký tự: chữ không dấu, số, dấu chấm, gạch ngang, gạch dưới");
        }
        if (password.length() < MIN_PASSWORD || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new DomainException(AuthErrorCode.USER_INVALID, "Mật khẩu cần từ 8 ký tự và không quá 72 byte");
        }
        var now = clock.instant();
        var hash = passwords.hash(password);
        var existing = users.findByUsername(name);
        existing.ifPresentOrElse(user -> {
            users.save(user.withPassword(hash));
            refreshTokens.revokeAllOfUser(user.id(), now);
        }, () -> users.save(new AppUser(UuidCreator.getTimeOrderedEpoch(), name, hash, true, 0, null, now)));
        return existing.isEmpty();
    }
}
