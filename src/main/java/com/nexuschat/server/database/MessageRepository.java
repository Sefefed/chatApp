package com.nexuschat.server.database;

import com.nexuschat.server.MessageRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * All database operations for the {@code messages} table.
 */
public class MessageRepository {

    private static final Logger LOG = LoggerFactory.getLogger(MessageRepository.class);
    private final DatabaseManager db = DatabaseManager.getInstance();

    // ── Create ────────────────────────────────────────────────────────────────

    /**
     * Persist a new message and return its generated ID, or -1 on failure.
     */
    public long saveMessage(String sender, String room, String content) {
        String sql = "INSERT INTO messages (sender, room, content, sent_at) VALUES (?, ?, ?, NOW())";
        try (PreparedStatement ps = db.getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sender);
            ps.setString(2, room);
            ps.setString(3, content);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getLong(1);
        } catch (SQLException e) {
            LOG.error("saveMessage failed (sender={}, room={})", sender, room, e);
        }
        return -1;
    }

    // ── Update ────────────────────────────────────────────────────────────────

    public boolean editMessage(long messageId, String newContent) {
        String sql = "UPDATE messages SET content = ?, edited = TRUE WHERE id = ? AND deleted = FALSE";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, newContent);
            ps.setLong(2, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.error("editMessage failed for id={}", messageId, e);
            return false;
        }
    }

    /** Soft-delete: sets deleted = TRUE rather than removing the row. */
    public boolean deleteMessage(long messageId) {
        String sql = "UPDATE messages SET deleted = TRUE WHERE id = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOG.error("deleteMessage failed for id={}", messageId, e);
            return false;
        }
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    /**
     * Fetch the most recent {@code limit} messages for a room,
     * returned in ascending (oldest-first) order for display.
     */
    public List<MessageRecord> getHistory(String room, int limit) {
        String sql = "SELECT id, sender, room, content, sent_at, edited " +
                     "FROM messages WHERE room = ? AND deleted = FALSE " +
                     "ORDER BY sent_at DESC LIMIT ?";
        List<MessageRecord> result = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, room);
            ps.setInt(2, limit);
            ResultSet rs = ps.executeQuery();
            // Collect in reverse so oldest is first
            List<MessageRecord> tmp = new ArrayList<>();
            while (rs.next()) {
                tmp.add(new MessageRecord(
                        rs.getLong("id"),
                        rs.getString("sender"),
                        rs.getString("room"),
                        rs.getString("content"),
                        rs.getString("sent_at"),
                        rs.getBoolean("edited")
                ));
            }
            for (int i = tmp.size() - 1; i >= 0; i--) result.add(tmp.get(i));
        } catch (SQLException e) {
            LOG.error("getHistory failed for room={}", room, e);
        }
        return result;
    }

    /**
     * Full-text keyword search within a room (falls back to LIKE if FULLTEXT
     * index is not available).
     */
    public List<MessageRecord> search(String room, String keyword) {
        String sql = "SELECT id, sender, room, content, sent_at, edited " +
                     "FROM messages WHERE room = ? AND content LIKE ? " +
                     "AND deleted = FALSE ORDER BY sent_at DESC LIMIT 100";
        List<MessageRecord> result = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, room);
            ps.setString(2, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(new MessageRecord(
                        rs.getLong("id"),
                        rs.getString("sender"),
                        rs.getString("room"),
                        rs.getString("content"),
                        rs.getString("sent_at"),
                        rs.getBoolean("edited")
                ));
            }
        } catch (SQLException e) {
            LOG.error("search failed for room={}, keyword={}", room, keyword, e);
        }
        return result;
    }
}
