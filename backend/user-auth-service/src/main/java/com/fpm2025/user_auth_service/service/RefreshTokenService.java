package com.fpm2025.user_auth_service.service;

import com.fpm2025.security.jwt.TokenBlacklistKey;
import com.fpm2025.user_auth_service.entity.RefreshToken;
import com.fpm2025.user_auth_service.entity.UserEntity;
import com.fpm2025.user_auth_service.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * Refresh token la chuoi ngau nhien, dung duoc mot lan. DB chi luu hash.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.jwt.refreshTokenExpirationMs:604800000}")
    private long refreshTokenDurationMs;

    @Transactional
    public String issue(UserEntity user) {
        refreshTokenRepository.deleteExpiredByUserId(user.getId(), Instant.now());

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .token(hash(rawToken))
                .expiresAt(Instant.now().plusMillis(refreshTokenDurationMs))
                .build());
        return rawToken;
    }

    /**
     * Dung refresh token va tra ve chu cua no. Token da dung ma bi gui lai la dau hieu bi danh cap,
     * khi do moi phien cua user bi thu hoi. noRollbackFor: lenh thu hoi van phai duoc ghi khi tra 401.
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public UserEntity consume(String rawToken) {
        RefreshToken token = refreshTokenRepository.findByToken(hash(rawToken))
                .orElseThrow(RefreshTokenService::invalidToken);
        UserEntity user = token.getUser();

        if (refreshTokenRepository.revokeIfActive(token.getId()) == 0) {
            log.warn("Refresh token reuse detected, revoking all sessions of user {}", user.getId());
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw invalidToken();
        }
        if (token.getExpiresAt().isBefore(Instant.now()) || !Boolean.TRUE.equals(user.getIsActive())) {
            throw invalidToken();
        }
        return user;
    }

    @Transactional
    public void revoke(String rawToken, Long userId) {
        refreshTokenRepository.revokeByTokenAndUserId(hash(rawToken), userId);
    }

    @Transactional
    public void revokeAll(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    private static String hash(String rawToken) {
        return TokenBlacklistKey.sha256(rawToken);
    }

    private static ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
    }
}
