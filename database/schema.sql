-- ═══════════════════════════════════════════════════════════════════════════
-- NexusChat — MySQL Database Schema
-- Run this script once to set up the database.
-- ═══════════════════════════════════════════════════════════════════════════

CREATE DATABASE IF NOT EXISTS nexuschat
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE nexuschat;

-- ── Users ─────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(32)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    avatar_url    VARCHAR(512) DEFAULT NULL,
    status        VARCHAR(20)  DEFAULT 'OFFLINE',
    last_seen     DATETIME     DEFAULT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_username (username)
) ENGINE=InnoDB;

-- ── Rooms ─────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS rooms (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(64)  NOT NULL UNIQUE,
    description VARCHAR(255) DEFAULT NULL,
    created_by  VARCHAR(32)  NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_room_name (name)
) ENGINE=InnoDB;

-- ── Room members ──────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS room_members (
    room_name VARCHAR(64) NOT NULL,
    username  VARCHAR(32) NOT NULL,
    joined_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (room_name, username),
    FOREIGN KEY (room_name) REFERENCES rooms(name) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── Messages ──────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS messages (
    id         BIGINT        AUTO_INCREMENT PRIMARY KEY,
    sender     VARCHAR(32)   NOT NULL,
    room       VARCHAR(64)   NOT NULL,
    content    TEXT          NOT NULL,
    reply_to   BIGINT        DEFAULT NULL,
    edited     BOOLEAN       NOT NULL DEFAULT FALSE,
    deleted    BOOLEAN       NOT NULL DEFAULT FALSE,
    sent_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_room_sent (room, sent_at),
    INDEX idx_sender    (sender),
    FULLTEXT  idx_content (content)
) ENGINE=InnoDB;

-- ── Reactions ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS reactions (
    message_id BIGINT      NOT NULL,
    username   VARCHAR(32) NOT NULL,
    emoji      VARCHAR(8)  NOT NULL,
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (message_id, username),
    FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── Sessions ──────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS sessions (
    token      VARCHAR(64)  NOT NULL PRIMARY KEY,
    username   VARCHAR(32)  NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME     NOT NULL,
    INDEX idx_session_user (username)
) ENGINE=InnoDB;

-- ── Seed: default General room ────────────────────────────────────────────────
INSERT IGNORE INTO rooms (name, description, created_by)
VALUES ('General', 'The default public room', 'system');
