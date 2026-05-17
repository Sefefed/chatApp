package com.nexuschat.server.database;

import com.nexuschat.server.UserRecord;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.Optional;

/**
 * All database operations for the {@code users} table.
 */
public class UserRepository {

    private static final Logger LOG = LoggerFactory.getLogger(UserRepository.class);
    private final DatabaseManager db = DatabaseManager.getInstance();

    // ── Create ────────────────────────────────────────────────────────────────

    /**
     * Insert a new user with a BCrypt-hashed password.
     * Returns false if the username already exists or a DB error occurs.
     */
    public boolean createUser(String username, String plainPassword) {
        String sql = "INSERT INTO users (username, password_hash, created_at) VALUES (?, ?, NOW())";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, BCrypt.hashpw(plainPassword, BCrypt.gensalt(12)));
            ps.executeUpdate();
            LOG.info("Created user: {}", username);
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            // Duplicate username
            return false;
        } catch (SQLException e) {
            LOG.error("createUser failed for {}", username, e);
            return false;
        }
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    public Optional<UserRecord> findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, avatar_url, status " +
                     "FROM users WHERE username = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(new UserRecord(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("avatar_url"),
                        rs.getString("status")
                ));
            }
        } catch (SQLException e) {
            LOG.error("findByUsername failed for {}", username, e);
        }
        return Optional.empty();
    }

    public boolean usernameExists(String username) {
        return findByUsername(username).isPresent();
    }

    // ── Update ────────────────────────────────────────────────────────────────

    public boolean updatePassword(String username, String newPlainPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE username = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, BCrypt.hashpw(newPlainPassword, BCrypt.gensalt(12)));
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.error("updatePassword failed for {}", username, e);
            return false;
        }
    }

    public boolean updateStatus(String username, String status) {
        String sql = "UPDATE users SET status = ?, last_seen = NOW() WHERE username = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.error("updateStatus failed for {}", username, e);
            return false;
        }
    }

    public boolean updateAvatarUrl(String username, String url) {
        String sql = "UPDATE users SET avatar_url = ? WHERE username = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, url);
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.error("updateAvatarUrl failed for {}", username, e);
            return false;
        }
    }
}
