package com.fpm_2025.api_gateway.filter;

import com.fpm2025.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import java.util.Collections;

/**
 * Duoc tao trong SecurityConfig. Khong danh dau @Component, neu khong WebFlux se chay filter nay hai lan.
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements WebFilter {
    static final String USER_ID_HEADER = "X-User-Id";
    static final String USER_EMAIL_HEADER = "X-User-Email";

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklist tokenBlacklist;

    @Override
    public Mono<Void> filter(ServerWebExchange originalExchange, WebFilterChain chain) {
        // Xoa header danh tinh do client tu gui len. Service phia sau tin X-User-Id, nen chi
        // gateway duoc phep dat header nay sau khi da xac thuc JWT.
        ServerWebExchange exchange = originalExchange.mutate()
                .request(r -> r.headers(h -> {
                    h.remove(USER_ID_HEADER);
                    h.remove(USER_EMAIL_HEADER);
                }))
                .build();

        String path = exchange.getRequest().getPath().value();
        
        // Skip JWT validation for public endpoints
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        String token = jwtTokenProvider.extractTokenFromHeader(authHeader);

        if (token == null || !jwtTokenProvider.validateToken(token)) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        // Khong hoi duoc Redis thi tu choi (503), khong cho qua token chua kiem tra
        return tokenBlacklist.contains(token)
                .map(revoked -> revoked ? HttpStatus.UNAUTHORIZED : HttpStatus.OK)
                .onErrorResume(e -> {
                    log.error("Cannot check token blacklist: {}", e.getMessage());
                    return Mono.just(HttpStatus.SERVICE_UNAVAILABLE);
                })
                .flatMap(status -> status == HttpStatus.OK
                        ? forwardAuthenticated(exchange, chain, token)
                        : reject(exchange, status));
    }

    private Mono<Void> forwardAuthenticated(ServerWebExchange exchange, WebFilterChain chain, String token) {
        String email = jwtTokenProvider.extractEmail(token);
        Long userId = jwtTokenProvider.extractUserId(token);

        // Add user info to headers for downstream services
        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(r -> r.headers(h -> {
                    h.set(USER_ID_HEADER, String.valueOf(userId));
                    h.set(USER_EMAIL_HEADER, email);
                }))
                .build();

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(email, null, Collections.emptyList());

        return chain.filter(modifiedExchange)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));
    }

    private static Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/api/v1/auth/register") ||
               path.startsWith("/api/v1/auth/login") ||
               path.startsWith("/api/v1/auth/google") ||
               path.startsWith("/api/v1/auth/refresh") ||
               path.startsWith("/v3/api-docs") ||
               path.startsWith("/swagger-ui") ||
               path.equals("/actuator/health") ||
               path.startsWith("/actuator/health/") ||
               path.equals("/actuator/info");
    }
}