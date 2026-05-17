package com.nexuschat.server.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Runs once at server startup and creates all required tables if they do not
 * already exist. Safe to call every time — uses CREATE TABLE IF NOT EXISTS.
 */
public class SchemaInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(SchemaInitializer.class);

    private final DatabaseManager db = DatabaseManager.getInstance();

    public void initialize() {
        if (!db.isAvailable()) {
            LOG.warn("SchemaInitializer: database not reachable — skipping schema setup");
            return;
        }

        LOG.info("Running schema initialization…");
        try (Connection conn = db.getConnection();
             Statement  stmt = conn.createStatement()) {

            // ── users ─────────────────────────────────────────────────────────
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    id            BIGINT       AUTO_INCREMENT PRIMARY KEY,
                    username      VARCHAR(32)  NOT NULL UNIQUE,
                    password_hash VARCHAR(255) NOT NULL,
                    avatar_url    VARCHAR(512) DEFAULT NULL,
                    status        VARCHAR(20)  DEFAULT 'OFFLINE',
                    last_seen     DATETIME     DEFAULT NULL,
                    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_username (username)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);

            // ── rooms ─────────────────────────────────────────────────────────
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS rooms (
                    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
                    name        VARCHAR(64)  NOT NULL UNIQUE,
                    description VARCHAR(255) DEFAULT NULL,
                    created_by  VARCHAR(32)  NOT NULL DEFAULT 'system',
                    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_room_name (name)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);

            // ── room_members ──────────────────────────────────────────────────
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS room_members (
                    room_name VARCHAR(64) NOT NULL,
                    username  VARCHAR(32) NOT NULL,
                    joined_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (room_name, username)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);

            // ── messages ──────────────────────────────────────────────────────
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS messages (
                    id       BIGINT   AUTO_INCREMENT PRIMARY KEY,
                    sender   VARCHAR(32)  NOT NULL,
                    room     VARCHAR(64)  NOT NULL,
                    content  TEXT         NOT NULL,
                    reply_to BIGINT       DEFAULT NULL,
                    edited   BOOLEAN      NOT NULL DEFAULT FALSE,
                    deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
                    sent_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_room_sent (room, sent_at),
                    INDEX idx_sender    (sender)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);

            // ── reactions ─────────────────────────────────────────────────────
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS reactions (
                    message_id BIGINT      NOT NULL,
                    username   VARCHAR(32) NOT NULL,
                    emoji      VARCHAR(8)  NOT NULL,
                    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (message_id, username)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);

            // ── sessions ──────────────────────────────────────────────────────
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS sessions (
                    token      VARCHAR(64)  NOT NULL PRIMARY KEY,
                    username   VARCHAR(32)  NOT NULL,
                    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    expires_at DATETIME     NOT NULL,
                    INDEX idx_session_user (username)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);

            // ── seed: General room ────────────────────────────────────────────
            stmt.executeUpdate("""
                INSERT IGNORE INTO rooms (name, description, created_by)
                VALUES ('General', 'The default public room', 'system')
            """);

            LOG.info("Schema initialization complete — all tables ready.");

        } catch (SQLException e) {
            LOG.error("Schema initialization failed", e);
        }
    }
}
