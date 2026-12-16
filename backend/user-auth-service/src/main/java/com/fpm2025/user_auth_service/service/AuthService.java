package com.fpm2025.user_auth_service.service;

import com.fpm2025.domain.event.UserCreatedEvent;
import com.fpm2025.user_auth_service.entity.UserEntity;
import com.fpm2025.user_auth_service.payload.request.UserLoginRequest;
import com.fpm2025.user_auth_service.payload.request.UserRegisterRequest;
import com.fpm2025.user_auth_service.repository.UserRepository;
import com.fpm2025.security.jwt.JwtTokenProvider;
import com.fpm2025.user_auth_service.exception.UserAlreadyExistsException;
import com.fpm2025.user_auth_service.exception.InvalidPasswordException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Authentication Service
 * 
 * Features:
 * - Email/Password authentication
 * - Google OAuth2 authentication
 * - JWT token generation & validation
 */
@Service
@Slf4j
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final GoogleTokenVerifier googleTokenVerifier;
    private final RefreshTokenService refreshTokenService;
    private final JwtBlacklistService jwtBlacklistService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String USER_CREATED_TOPIC = "user.created";

    /** Hash cua mot mat khau khong ai biet, dung khi email khong ton tai. */
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            GoogleTokenVerifier googleTokenVerifier,
            RefreshTokenService refreshTokenService,
            JwtBlacklistService jwtBlacklistService,
            KafkaTemplate<String, Object> kafkaTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.googleTokenVerifier = googleTokenVerifier;
        this.refreshTokenService = refreshTokenService;
        this.jwtBlacklistService = jwtBlacklistService;
        this.kafkaTemplate = kafkaTemplate;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Map<String, Object> login(UserLoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        UserEntity user = userRepository.findByEmail(request.getEmail()).orElse(null);

        // Email sai va mat khau sai phai tra loi giong nhau, ca noi dung lan thoi gian,
        // de khong do duoc email nao da dang ky. Vi vay luon chay BCrypt mot lan.
        String hash = user != null && user.getHashedPassword() != null ? user.getHashedPassword() : dummyPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), hash);
        if (user == null || user.getHashedPassword() == null || !passwordMatches) {
            throw new InvalidPasswordException("Invalid email or password");
        }

        // Update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        log.info("Login successful for user: {}", user.getEmail());

        return buildAuthResponse(user);
    }

    @Transactional
    public Map<String, Object> register(UserRegisterRequest request) {
        log.info("Registration attempt for email: {}", request.getEmail());

        // Check if user already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException(
                "User already exists with email: " + request.getEmail());
        }

        // Create new user
        UserEntity user = UserEntity.builder()
            .email(request.getEmail())
            .username(request.getUsername())
            .hashedPassword(passwordEncoder.encode(request.getPassword()))
            .build();

        UserEntity savedUser = userRepository.save(user);

        // [Kafka] Publish user.created event → wallet-service tạo ví mặc định
        publishUserCreatedEvent(savedUser);

        log.info("Registration successful for user: {}", savedUser.getEmail());

        return buildAuthResponse(savedUser);
    }

    @Transactional
    public Map<String, Object> loginWithGoogle(String googleToken) {
        log.info("Google login attempt");

        GoogleTokenVerifier.GoogleUser googleUser = googleTokenVerifier.verify(googleToken);

        // Tìm hoặc tạo user
        UserEntity user = userRepository.findByEmail(googleUser.email())
            .orElseGet(() -> createGoogleUser(googleUser));

        // Update Google ID nếu chưa có
        if (user.getGoogleId() == null) {
            user.setGoogleId(googleUser.id());
        }

        // Update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        log.info("Google login successful for user: {}", user.getEmail());

        return buildAuthResponse(user);
    }

    /** Doi refresh token lay cap token moi. Refresh token cu het hieu luc ngay. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public Map<String, Object> refresh(String refreshToken) {
        return buildAuthResponse(refreshTokenService.consume(refreshToken));
    }

    public Map<String, Object> validateToken(String token) {
        log.info("Token validation request");

        try {
            if (jwtBlacklistService.isTokenBlacklisted(token)) {
                throw new RuntimeException("Token is blacklisted");
            }
            if (!jwtTokenProvider.validateToken(token)) {
                throw new RuntimeException("Token is expired or invalid");
            }
            Long userId = jwtTokenProvider.extractUserId(token);
            String email = jwtTokenProvider.extractEmail(token);

            UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

            Map<String, Object> response = new HashMap<>();
            response.put("valid", true);
            response.put("userId", userId);
            response.put("email", email);
            response.put("username", user.getUsername());

            return response;

        } catch (Exception e) {
            log.error("Token validation failed", e);
            Map<String, Object> response = new HashMap<>();
            response.put("valid", false);
            response.put("error", e.getMessage());
            return response;
        }
    }

    /**
     * Chan access token hien tai va thu hoi refresh token.
     * Client khong gui refresh token thi thu hoi moi phien cua user.
     */
    @Transactional
    public void logout(String token, String refreshToken) {
        if (!jwtTokenProvider.validateToken(token)) {
            return; // Token da het han hoac khong hop le: khong con gi de thu hoi
        }
        Long userId = jwtTokenProvider.extractUserId(token);
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenService.revoke(refreshToken, userId);
        } else {
            refreshTokenService.revokeAll(userId);
        }
        jwtBlacklistService.blacklistToken(token, jwtTokenProvider.getRemainingExpiration(token));
        log.info("User {} logged out, token blacklisted.", userId);
    }

    // ==================== Private Methods ====================

    private UserEntity createGoogleUser(GoogleTokenVerifier.GoogleUser googleUser) {
        log.info("Creating new user from Google: {}", googleUser.email());

        UserEntity user = UserEntity.builder()
            .email(googleUser.email())
            .username(googleUser.name())
            .googleId(googleUser.id())
            // No password for Google users
            .build();

        UserEntity saved = userRepository.save(user);

        // [Kafka] Publish user.created event → wallet-service tạo ví mặc định
        publishUserCreatedEvent(saved);

        return saved;
    }

    private Map<String, Object> buildAuthResponse(UserEntity user) {
        Map<String, Object> response = new HashMap<>();
        
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("email", user.getEmail());
        userInfo.put("username", user.getUsername());
        userInfo.put("googleId", user.getGoogleId());

        response.put("token", jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), null));
        response.put("refreshToken", refreshTokenService.issue(user));
        response.put("user", userInfo);
        response.put("expiresIn", jwtTokenProvider.getExpiration());

        return response;
    }

    /**
     * Publish Kafka event 'user.created' sau khi user đăng ký thành công.
     * wallet-service sẽ consume event này để tạo ví mặc định (CASH) cho user.
     *
     * ⚠️ QUAN TRỌNG: Phải publish đúng kiểu UserCreatedEvent (strongly-typed),
     * không dùng raw Map<String,Object> vì consumer bên wallet-service dùng
     * JsonDeserializer để deserialize thành UserCreatedEvent.
     */
    private void publishUserCreatedEvent(UserEntity user) {
        try {
            UserCreatedEvent event = UserCreatedEvent.builder()
                    .userId(user.getId())
                    .email(user.getEmail())
                    .username(user.getUsername())
                    .createdAt(user.getCreatedAt() != null
                            ? user.getCreatedAt().toString()
                            : LocalDateTime.now().toString())
                    .build();

            kafkaTemplate.send(USER_CREATED_TOPIC, String.valueOf(user.getId()), event);
            log.info("Kafka: Published UserCreatedEvent for userId={} email={}",
                    user.getId(), user.getEmail());
        } catch (Exception e) {
            // Non-blocking: không để Kafka failure làm fail registration
            log.error("Kafka: Failed to publish UserCreatedEvent for userId={}: {}",
                    user.getId(), e.getMessage(), e);
        }
    }
}