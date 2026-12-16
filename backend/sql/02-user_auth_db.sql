-- ============================================================================
-- FPM-2025 Database: user_auth_db
-- Service: user-auth-service (Port 8081)
-- Database: MySQL 8.x | Charset: utf8mb4
-- Dựa trên: business_rules.md (BR-AUTH-01 → BR-AUTH-07)
-- Cập nhật: 2026-03-28
-- ============================================================================

CREATE DATABASE IF NOT EXISTS user_auth_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE user_auth_db;

-- ============================================================================
-- 1. USERS TABLE
-- BR-AUTH-01: Email phải duy nhất
-- BR-AUTH-03: Password hash BCrypt
-- BR-AUTH-04: JWT chứa userId, email, role, expiration
-- ============================================================================
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT        AUTO_INCREMENT PRIMARY KEY,
    email           VARCHAR(255)  NOT NULL,
    phone_number    VARCHAR(20)   NULL,
    google_id       VARCHAR(255)  NULL,
    username        VARCHAR(100)  NULL,
    avatar_url      VARCHAR(500)  NULL,
    hashed_password VARCHAR(255)  NULL,                 -- BR-AUTH-03: BCrypt hash
    role            VARCHAR(20)   NOT NULL DEFAULT 'USER',
    is_active       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_login      TIMESTAMP     NULL,

    UNIQUE KEY uk_users_email     (email),              -- BR-AUTH-01
    UNIQUE KEY uk_users_google_id (google_id),
    UNIQUE KEY uk_users_username  (username),
    UNIQUE KEY uk_users_phone     (phone_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_users_email      ON users(email);
CREATE INDEX idx_users_google_id  ON users(google_id);
CREATE INDEX idx_users_last_login ON users(last_login);
CREATE INDEX idx_users_role       ON users(role);
CREATE INDEX idx_users_active     ON users(is_active);

-- ============================================================================
-- 2. REFRESH_TOKENS TABLE
-- BR-AUTH-05: JWT hết hạn → dùng refresh token
-- ============================================================================
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    token       VARCHAR(500) NOT NULL,
    device_info VARCHAR(255) NULL,                      -- Tên thiết bị (optional)
    expires_at  TIMESTAMP    NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_refresh_tokens_token (token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

-- ============================================================================
-- 3. ROLES TABLE (RBAC)
-- ============================================================================
CREATE TABLE IF NOT EXISTS roles (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uk_roles_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. USER_ROLES TABLE (Many-to-Many RBAC)
-- ============================================================================
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 5. FAMILIES TABLE
-- BR-FAM: Quản lý tài chính gia đình / nhóm
-- ============================================================================
CREATE TABLE IF NOT EXISTS families (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description VARCHAR(500) NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 6. FAMILY_MEMBERS TABLE
-- Role: OWNER | ADMIN | MEMBER
-- ============================================================================
CREATE TABLE IF NOT EXISTS family_members (
    id         BIGINT      AUTO_INCREMENT PRIMARY KEY,
    family_id  BIGINT      NOT NULL,
    user_id    BIGINT      NOT NULL,
    role       VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    joined_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uk_family_user (family_id, user_id),
    CONSTRAINT fk_family_members_family FOREIGN KEY (family_id) REFERENCES families(id) ON DELETE CASCADE,
    CONSTRAINT fk_family_members_user   FOREIGN KEY (user_id)   REFERENCES users(id)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_family_members_family ON family_members(family_id);
CREATE INDEX idx_family_members_user   ON family_members(user_id);

-- ============================================================================
-- 7. USER_PREFERENCES TABLE
-- Cài đặt cá nhân: ngôn ngữ, tiền tệ, theme, timezone
-- ============================================================================
CREATE TABLE IF NOT EXISTS user_preferences (
    id         BIGINT      AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT      NOT NULL UNIQUE,
    language   VARCHAR(10) NOT NULL DEFAULT 'vi',
    currency   VARCHAR(3)  NOT NULL DEFAULT 'VND',
    theme      VARCHAR(20) NOT NULL DEFAULT 'LIGHT',
    timezone   VARCHAR(50) NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_user_prefs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 8. LOGIN_ATTEMPTS TABLE
-- BR-SEC-03: Rate limit login: 5 attempts / 5 phút / IP
-- ============================================================================
CREATE TABLE IF NOT EXISTS login_attempts (
    id           BIGINT       AUTO_INCREMENT PRIMARY KEY,
    email        VARCHAR(255) NOT NULL,
    ip_address   VARCHAR(45)  NOT NULL,                 -- IPv4 + IPv6
    success      BOOLEAN      NOT NULL DEFAULT FALSE,
    attempted_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_login_attempts_email_ip ON login_attempts(email, ip_address, attempted_at);

-- ============================================================================
-- 9. FAMILY_INVITATIONS TABLE
-- BR-FAM-04: Mời thành viên gia đình qua email
-- ============================================================================
CREATE TABLE IF NOT EXISTS family_invitations (
    id             BIGINT       AUTO_INCREMENT PRIMARY KEY,
    family_id      BIGINT       NOT NULL,
    inviter_id     BIGINT       NOT NULL,
    invitee_email  VARCHAR(255) NOT NULL,
    role           VARCHAR(20)  NOT NULL DEFAULT 'MEMBER',
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING', -- PENDING, ACCEPTED, REJECTED, EXPIRED
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at   TIMESTAMP    NULL,

    CONSTRAINT fk_invitations_family FOREIGN KEY (family_id) REFERENCES families(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_invitations_family ON family_invitations(family_id);
CREATE INDEX idx_invitations_email  ON family_invitations(invitee_email);

-- ============================================================================
-- SEED DATA: Default Roles
-- ============================================================================
INSERT IGNORE INTO roles (name, description) VALUES
    ('USER',  'Standard user role'),
    ('ADMIN', 'Administrator role');
