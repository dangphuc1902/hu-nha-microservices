package com.fpm2025.user_auth_service.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Kiem tra Google ID token.
 *
 * Google chi xac nhan token con han va dung chu ky. Token do co the duoc cap cho mot ung dung khac,
 * nen o day phai tu kiem tra them: aud (dung client id cua app nay), iss va email_verified.
 */
@Component
@Slf4j
public class GoogleTokenVerifier {

    private static final String TOKEN_INFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token={token}";
    private static final Set<String> VALID_ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");

    private final WebClient webClient;
    private final List<String> clientIds;

    public GoogleTokenVerifier(
            WebClient.Builder webClientBuilder,
            @Value("${app.google.client-ids:}") List<String> clientIds) {
        this.webClient = webClientBuilder.build();
        this.clientIds = clientIds.stream().map(String::trim).filter(id -> !id.isEmpty()).toList();
    }

    public GoogleUser verify(String idToken) {
        if (clientIds.isEmpty()) {
            log.warn("Google login rejected: app.google.client-ids is not configured");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google login is not configured");
        }

        Map<String, Object> claims = fetchClaims(idToken);

        boolean valid = claims != null
                && clientIds.contains(claim(claims, "aud"))
                && VALID_ISSUERS.contains(claim(claims, "iss"))
                && "true".equals(claim(claims, "email_verified"))
                && !claim(claims, "email").isBlank()
                && !claim(claims, "sub").isBlank();
        if (!valid) {
            throw invalidToken();
        }

        return new GoogleUser(claim(claims, "sub"), claim(claims, "email"), (String) claims.get("name"));
    }

    private Map<String, Object> fetchClaims(String idToken) {
        try {
            return webClient.get()
                    .uri(TOKEN_INFO_URL, idToken)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() { })
                    .block();
        } catch (WebClientResponseException.BadRequest e) {
            throw invalidToken();
        } catch (WebClientException e) {
            // Khong log exception goc: URL trong do chua ID token
            log.error("Cannot reach Google token endpoint: {}", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cannot verify Google token");
        }
    }

    private static String claim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        return value == null ? "" : value.toString();
    }

    private static ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google token");
    }

    public record GoogleUser(String id, String email, String name) {
    }
}
