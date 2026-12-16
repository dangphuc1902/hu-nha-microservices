package com.fpm_2025.api_gateway.filter;

import com.fpm2025.security.jwt.TokenBlacklistKey;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Doc danh sach token da dang xuat do user-auth-service ghi vao Redis. */
@Component
@RequiredArgsConstructor
public class TokenBlacklist {

    private final ReactiveStringRedisTemplate redisTemplate;

    public Mono<Boolean> contains(String token) {
        return redisTemplate.hasKey(TokenBlacklistKey.of(token));
    }
}
