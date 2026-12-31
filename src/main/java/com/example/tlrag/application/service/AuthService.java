package com.example.tlrag.application.service;

import com.example.tlrag.application.port.inbound.AuthUseCase;
import com.example.tlrag.application.port.outbound.AccessTokenPort;
import com.example.tlrag.application.port.outbound.PasswordHasherPort;
import com.example.tlrag.application.port.outbound.RefreshTokenRepositoryPort;
import com.example.tlrag.application.port.outbound.UserRepositoryPort;
import com.example.tlrag.domain.exception.AuthErrorCode;
import com.example.tlrag.domain.exception.DomainException;
import com.example.tlrag.domain.model.AppUser;
import com.example.tlrag.domain.model.RefreshToken;
import com.example.tlrag.domain.model.TokenLifetimes;
import com.github.f4b6a3.uuid.UuidCreator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

/**
 * Access token ngắn hạn, không lưu. Refresh token dài hạn, lưu bản băm và mỗi lần dùng là
 * đổi cái mới, nhờ đó phát hiện được token bị đánh cắp.
 */
@Slf4j
@Service
@RequiredArgsConstructor
// lỗi nghiệp vụ không được hoàn tác: số lần sai mật khẩu và việc hủy phiên phải được lưu lại
@Transactional(noRollbackFor = DomainException.class)
public class AuthService implements AuthUseCase {

    // mất mạng hoặc tải lại trang đúng lúc đang đổi thì trình duyệt còn giữ token vừa hủy;
    // dùng lại trong khoảng này không coi là đánh cắp
    private static final Duration REUSE_GRACE = Duration.ofSeconds(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepositoryPort users;
    private final RefreshTokenRepositoryPort refreshTokens;
    private final PasswordHasherPort passwords;
    private final AccessTokenPort accessTokens;
    private final TokenLifetimes lifetimes;
    private final Clock clock;

    @Override
    public Tokens login(String username, String password) {
        var now = clock.instant();
        var user = users.findByUsername(username.strip().toLowerCase(Locale.ROOT)).orElse(null);
        if (user != null && user.lockedAt(now)) {
            throw new DomainException(AuthErrorCode.LOGIN_LOCKED, "Đăng nhập sai quá nhiều lần");
        }
        if (!passwords.matches(password, user == null ? null : user.passwordHash()) || !user.enabled()) {
            if (user != null) {
                users.save(user.loginFailed(now));
            }
            // không nói rõ sai tên hay sai mật khẩu, để không dò được tên nào có thật
            throw new DomainException(AuthErrorCode.LOGIN_FAILED, "Sai tên đăng nhập hoặc mật khẩu");
        }
        users.save(user.loginSucceeded());
        return issue(user, UUID.randomUUID());
    }

    @Override
    public Tokens refresh(String refreshToken) {
        var now = clock.instant();
        var token = refreshTokens.findByHashForUpdate(hash(refreshToken))
                .filter(found -> found.activeAt(now))
                .orElseThrow(AuthService::sessionExpired);
        if (token.usedAt() == null) {
            refreshTokens.save(token.usedNow(now));
        } else if (token.usedAt().plus(REUSE_GRACE).isBefore(now)) {
            // token đã đổi mà có người dùng lại: không biết ai là chủ thật nên hủy cả phiên
            refreshTokens.revokeFamily(token.familyId(), now);
            log.warn("Refresh token reuse detected, session revoked: user={}", token.userId());
            throw sessionExpired();
        }
        var user = users.findById(token.userId()).filter(AppUser::enabled).orElseThrow(AuthService::sessionExpired);
        return issue(user, token.familyId());
    }

    @Override
    public void logout(String refreshToken) {
        refreshTokens.findByHashForUpdate(hash(refreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.familyId(), clock.instant()));
    }

    private Tokens issue(AppUser user, UUID familyId) {
        var now = clock.instant();
        var bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        var raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(UuidCreator.getTimeOrderedEpoch(), user.id(), familyId, hash(raw),
                now.plus(lifetimes.refresh()), null, null, now));
        return new Tokens(user.username(), accessTokens.issue(user, lifetimes.access()), lifetimes.access(), raw,
                lifetimes.refresh());
    }

    // token đã ngẫu nhiên 256 bit nên băm nhanh là đủ, không cần BCrypt như mật khẩu
    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static DomainException sessionExpired() {
        return new DomainException(AuthErrorCode.SESSION_EXPIRED, "Phiên đăng nhập đã hết hạn");
    }
}
