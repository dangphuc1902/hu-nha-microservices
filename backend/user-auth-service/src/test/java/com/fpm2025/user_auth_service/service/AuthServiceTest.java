package com.fpm2025.user_auth_service.service;

import com.fpm2025.security.jwt.JwtProperties;
import com.fpm2025.security.jwt.JwtTokenProvider;
import com.fpm2025.user_auth_service.entity.UserEntity;
import com.fpm2025.user_auth_service.exception.InvalidPasswordException;
import com.fpm2025.user_auth_service.payload.request.UserLoginRequest;
import com.fpm2025.user_auth_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "an@example.com";

    @Mock private UserRepository userRepository;
    @Mock private GoogleTokenVerifier googleTokenVerifier;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private JwtBlacklistService jwtBlacklistService;
    @Mock private KafkaTemplate<String, Object> kafkaTemplate;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private JwtTokenProvider jwtTokenProvider;
    private AuthService authService;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("test-secret-key-at-least-512-bits-long-for-the-hmac-sha-512-algorithm-used-here");
        jwtTokenProvider = new JwtTokenProvider(properties);
        authService = new AuthService(userRepository, passwordEncoder, jwtTokenProvider, googleTokenVerifier,
                refreshTokenService, jwtBlacklistService, kafkaTemplate);
        user = UserEntity.builder().id(7L).email(EMAIL).username("An")
                .hashedPassword(passwordEncoder.encode("Right123!")).build();
        lenient().when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    private static UserLoginRequest login(String email, String password) {
        UserLoginRequest request = new UserLoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    @Test
    void loginReturnsAccessAndRefreshToken() {
        when(refreshTokenService.issue(user)).thenReturn("refresh-1");

        Map<String, Object> response = authService.login(login(EMAIL, "Right123!"));

        assertThat(response).containsEntry("refreshToken", "refresh-1");
        assertThat(jwtTokenProvider.validateToken((String) response.get("token"))).isTrue();
    }

    @Test
    void loginDoesNotRevealWhetherEmailExists() {
        Throwable wrongPassword = catchThrowable(() -> authService.login(login(EMAIL, "Wrong123!")));
        Throwable unknownEmail = catchThrowable(() -> authService.login(login("nobody@example.com", "Wrong123!")));

        assertThat(wrongPassword).isInstanceOf(InvalidPasswordException.class);
        assertThat(unknownEmail).hasSameClassAs(wrongPassword).hasMessage(wrongPassword.getMessage());
    }

    @Test
    void googleOnlyAccountCannotLoginWithPassword() {
        user.setHashedPassword(null);

        assertThat(catchThrowable(() -> authService.login(login(EMAIL, "Right123!"))))
                .isInstanceOf(InvalidPasswordException.class);
    }

    @Test
    void logoutBlacklistsAccessTokenAndRevokesOnlyTheGivenSession() {
        String token = jwtTokenProvider.generateAccessToken(7L, EMAIL, null);

        authService.logout(token, "refresh-1");

        verify(jwtBlacklistService).blacklistToken(eq(token), anyLong());
        verify(refreshTokenService).revoke("refresh-1", 7L);
        verify(refreshTokenService, never()).revokeAll(any());
    }

    @Test
    void logoutWithoutRefreshTokenRevokesAllSessions() {
        authService.logout(jwtTokenProvider.generateAccessToken(7L, EMAIL, null), null);

        verify(refreshTokenService).revokeAll(7L);
    }

    @Test
    void logoutIgnoresForgedToken() {
        authService.logout("not-a-jwt", null);

        verifyNoInteractions(jwtBlacklistService, refreshTokenService);
    }

    @Test
    void refreshJwtIsNotAcceptedAsAccessToken() {
        assertThat(jwtTokenProvider.validateToken(jwtTokenProvider.generateRefreshToken(7L, EMAIL))).isFalse();
    }
}
