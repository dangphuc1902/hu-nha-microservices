package com.fpm2025.user_auth_service.service;

import com.fpm2025.security.jwt.TokenBlacklistKey;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class JwtBlacklistService {

    private final StringRedisTemplate redisTemplate;

    public void blacklistToken(String token, long remainingMillis) {
        if (remainingMillis <= 0) {
            return; // Token da het han, khong can chan nua
        }
        redisTemplate.opsForValue().set(TokenBlacklistKey.of(token), "1", Duration.ofMillis(remainingMillis));
    }

    public boolean isTokenBlacklisted(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(TokenBlacklistKey.of(token)));
    }
}
