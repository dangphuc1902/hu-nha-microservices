-- ============================================================================
-- FPM-2025 Database: notification_db
-- Service: notification-service (Port 8085)
-- Database: MySQL 8.x
-- Cập nhật: 2026-03-27
-- ============================================================================

CREATE DATABASE IF NOT EXISTS notification_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE notification_db;

-- ============================================================================
-- 1. FCM_TOKENS — Firebase Cloud Messaging device tokens
-- ============================================================================
CREATE TABLE IF NOT EXISTS fcm_tokens (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    device_id   VARCHAR(255) NOT NULL,
    fcm_token   VARCHAR(500) NOT NULL,
    device_type VARCHAR(20)  NOT NULL DEFAULT 'ANDROID', -- ANDROID, IOS, WEB
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_fcm_device (user_id, device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_fcm_user_id ON fcm_tokens(user_id);
CREATE INDEX idx_fcm_active  ON fcm_tokens(user_id, is_active);

-- ============================================================================
-- 2. BANK_NOTIFICATIONS — Raw SMS/notification từ thiết bị Android
-- ============================================================================
CREATE TABLE IF NOT EXISTS bank_notifications (
    id             BIGINT        AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT        NOT NULL,
    bank_name      VARCHAR(100)  NOT NULL,
    raw_content    TEXT          NOT NULL,
    parsed_amount  DECIMAL(15,2) NULL,
    parsed_type    VARCHAR(20)   NULL, -- EXPENSE, INCOME
    parsed_account VARCHAR(100)  NULL,
    parsed_note    TEXT          NULL,
    is_processed   BOOLEAN       NOT NULL DEFAULT FALSE,
    transaction_id BIGINT        NULL,
    checksum       VARCHAR(64)   NULL,    -- MD5 của raw_content để dedup
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at   TIMESTAMP     NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_bank_notif_user_id    ON bank_notifications(user_id);
CREATE INDEX idx_bank_notif_processed  ON bank_notifications(is_processed);
CREATE INDEX idx_bank_notif_checksum   ON bank_notifications(checksum);
CREATE INDEX idx_bank_notif_created_at ON bank_notifications(created_at);

-- ============================================================================
-- 3. NOTIFICATION_HISTORY — Lịch sử push notification gửi đến user
-- ============================================================================
CREATE TABLE IF NOT EXISTS notification_history (
    id           BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    title        VARCHAR(255) NOT NULL,
    body         TEXT         NOT NULL,
    type         VARCHAR(50)  NOT NULL,    -- TRANSACTION, BUDGET_ALERT, FAMILY_INVITE, SYSTEM
    payload_json TEXT         NULL,
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    sent_via     VARCHAR(20)  NOT NULL DEFAULT 'FCM', -- FCM, EMAIL, SMS
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING', -- SENT, FAILED, PENDING
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at      TIMESTAMP    NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_notif_user_id   ON notification_history(user_id);
CREATE INDEX idx_notif_unread    ON notification_history(user_id, is_read);
CREATE INDEX idx_notif_type      ON notification_history(type);
CREATE INDEX idx_notif_created   ON notification_history(created_at);
