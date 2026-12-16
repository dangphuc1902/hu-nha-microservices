package com.fpm2025.user_auth_service.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleTokenVerifierTest {

    private static final String CLIENT_ID = "my-app.apps.googleusercontent.com";

    private static GoogleTokenVerifier verifier(List<String> clientIds, HttpStatus status, String body) {
        WebClient.Builder builder = WebClient.builder().exchangeFunction(request -> Mono.just(
                ClientResponse.create(status).header("Content-Type", MediaType.APPLICATION_JSON_VALUE).body(body).build()));
        return new GoogleTokenVerifier(builder, clientIds);
    }

    private static String claims(String aud, String iss, String emailVerified, String email) {
        return """
                {"aud":"%s","iss":"%s","email_verified":"%s","email":"%s","sub":"123","name":"An"}
                """.formatted(aud, iss, emailVerified, email);
    }

    @Test
    void acceptsTokenIssuedForThisApp() {
        var verifier = verifier(List.of(CLIENT_ID), HttpStatus.OK,
                claims(CLIENT_ID, "https://accounts.google.com", "true", "an@example.com"));

        assertThat(verifier.verify("token")).isEqualTo(new GoogleTokenVerifier.GoogleUser("123", "an@example.com", "An"));
    }

    @ParameterizedTest
    @CsvSource({
            "other-app.apps.googleusercontent.com, https://accounts.google.com, true, an@example.com",
            CLIENT_ID + ", https://evil.example, true, an@example.com",
            CLIENT_ID + ", https://accounts.google.com, false, an@example.com",
            CLIENT_ID + ", https://accounts.google.com, true, ''",
    })
    void rejectsTokenWithWrongClaims(String aud, String iss, String emailVerified, String email) {
        var verifier = verifier(List.of(CLIENT_ID), HttpStatus.OK, claims(aud, iss, emailVerified, email));

        assertStatus(verifier, HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsTokenRefusedByGoogle() {
        assertStatus(verifier(List.of(CLIENT_ID), HttpStatus.BAD_REQUEST, "{}"), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void isDisabledWhenNoClientIdIsConfigured() {
        var verifier = verifier(List.of(""), HttpStatus.OK,
                claims("", "https://accounts.google.com", "true", "an@example.com"));

        assertStatus(verifier, HttpStatus.SERVICE_UNAVAILABLE);
    }

    private static void assertStatus(GoogleTokenVerifier verifier, HttpStatus expected) {
        assertThatThrownBy(() -> verifier.verify("token"))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }
}
