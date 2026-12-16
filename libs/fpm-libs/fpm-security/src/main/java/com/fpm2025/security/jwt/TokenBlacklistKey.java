package com.fpm2025.security.jwt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Khoa Redis cua token da dang xuat. user-auth-service ghi, api-gateway doc, nen hai ben phai dung chung.
 * Chi luu SHA-256 cua token: ai doc duoc Redis cung khong lay lai duoc token.
 */
public final class TokenBlacklistKey {

    private static final String PREFIX = "blacklist:token:";

    private TokenBlacklistKey() {
    }

    public static String of(String token) {
        return PREFIX + sha256(token);
    }

    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
