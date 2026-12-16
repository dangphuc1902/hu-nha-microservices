package com.fpm_2025.api_gateway;

import com.fpm2025.security.jwt.JwtTokenProvider;
import com.fpm_2025.api_gateway.filter.TokenBlacklist;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureWebTestClient
class GatewaySecurityTest {

    /** Duong dan khong co route: qua duoc lop bao mat thi nhan 404. */
    private static final String NO_ROUTE = "/api/v1/no-such-route";

    @Autowired private WebTestClient client;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @MockitoBean private TokenBlacklist tokenBlacklist;

    private String token;

    @BeforeEach
    void setUp() {
        token = jwtTokenProvider.generateAccessToken(1L, "an@example.com", null);
    }

    private void expect(String path, HttpStatus status) {
        client.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange().expectStatus().isEqualTo(status);
    }

    @Test
    void validTokenPasses() {
        when(tokenBlacklist.contains(token)).thenReturn(Mono.just(false));

        expect(NO_ROUTE, HttpStatus.NOT_FOUND);
    }

    @Test
    void loggedOutTokenIsRejected() {
        when(tokenBlacklist.contains(token)).thenReturn(Mono.just(true));

        expect(NO_ROUTE, HttpStatus.UNAUTHORIZED);
    }

    @Test
    void requestIsRefusedWhenBlacklistCannotBeChecked() {
        when(tokenBlacklist.contains(token)).thenReturn(Mono.error(new IllegalStateException("redis down")));

        expect(NO_ROUTE, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void missingOrForgedTokenIsRejected() {
        client.get().uri(NO_ROUTE).exchange().expectStatus().isUnauthorized();
        token = "forged";
        expect(NO_ROUTE, HttpStatus.UNAUTHORIZED);
    }

    @Test
    void internalUserLookupIsNotExposed() {
        when(tokenBlacklist.contains(token)).thenReturn(Mono.just(false));

        expect("/api/v1/users/find-by-email?email=an@example.com", HttpStatus.FORBIDDEN);
    }

    @Test
    void corsAllowsOnlyConfiguredOrigins() {
        preflight("http://localhost:3000").expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000");
        preflight("https://evil.example").expectStatus().isForbidden()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    private WebTestClient.ResponseSpec preflight(String origin) {
        return client.options().uri("http://api.example" + NO_ROUTE)
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange();
    }
}
