package com.fpm2025.user_auth_service.service;

import com.fpm2025.user_auth_service.entity.RefreshToken;
import com.fpm2025.user_auth_service.entity.UserEntity;
import com.fpm2025.user_auth_service.repository.RefreshTokenRepository;
import com.fpm2025.user_auth_service.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Chay voi DB that (H2) va khong boc transaction cua test, de thay dung nhung gi da duoc commit. */
@DataJpaTest
@Import(RefreshTokenService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class RefreshTokenServiceTest {

    @Autowired private RefreshTokenService refreshTokenService;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private UserRepository userRepository;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        user = userRepository.save(UserEntity.builder().email("an@example.com").username("An").hashedPassword("x").build());
    }

    @AfterEach
    void tearDown() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void storesOnlyTheHash() {
        String rawToken = refreshTokenService.issue(user);

        assertThat(refreshTokenRepository.findAll()).singleElement()
                .extracting(RefreshToken::getToken).isNotEqualTo(rawToken);
    }

    @Test
    void tokenWorksOnceAndReuseRevokesEverySession() {
        String first = refreshTokenService.issue(user);
        String otherDevice = refreshTokenService.issue(user);

        assertThat(refreshTokenService.consume(first).getId()).isEqualTo(user.getId());

        assertUnauthorized(first);
        assertUnauthorized(otherDevice);
    }

    @Test
    void rejectsExpiredToken() {
        String token = refreshTokenService.issue(user);
        RefreshToken stored = refreshTokenRepository.findAll().get(0);
        stored.setExpiresAt(Instant.now().minusSeconds(1));
        refreshTokenRepository.save(stored);

        assertUnauthorized(token);
    }

    @Test
    void rejectsDeactivatedUser() {
        String token = refreshTokenService.issue(user);
        user.setIsActive(false);
        userRepository.save(user);

        assertUnauthorized(token);
    }

    @Test
    void userCannotRevokeSomeoneElsesToken() {
        String token = refreshTokenService.issue(user);

        refreshTokenService.revoke(token, user.getId() + 1);

        assertThat(refreshTokenService.consume(token).getId()).isEqualTo(user.getId());
    }

    private void assertUnauthorized(String token) {
        assertThatThrownBy(() -> refreshTokenService.consume(token))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
