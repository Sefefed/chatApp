package com.nexuschat.server.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Database operations for the {@code rooms} and {@code room_members} tables.
 */
public class RoomRepository {

    private static final Logger LOG = LoggerFactory.getLogger(RoomRepository.class);
    private final DatabaseManager db = DatabaseManager.getInstance();

    // ── Rooms ─────────────────────────────────────────────────────────────────

    public boolean createRoom(String name, String description, String createdBy) {
        String sql = "INSERT IGNORE INTO rooms (name, description, created_by) VALUES (?, ?, ?)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setString(3, createdBy);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            LOG.error("createRoom failed for {}", name, e);
            return false;
        }
    }

    /** Returns all room names stored in the database. */
    public List<String> getAllRoomNames() {
        List<String> names = new ArrayList<>();
        String sql = "SELECT name FROM rooms ORDER BY created_at ASC";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) names.add(rs.getString("name"));
        } catch (SQLException e) {
            LOG.error("getAllRoomNames failed", e);
        }
        return names;
    }

    // ── Members ───────────────────────────────────────────────────────────────

    public void addMember(String roomName, String username) {
        String sql = "INSERT IGNORE INTO room_members (room_name, username) VALUES (?, ?)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, roomName);
            ps.setString(2, username);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("addMember failed ({}, {})", roomName, username, e);
        }
    }

    public void removeMember(String roomName, String username) {
        String sql = "DELETE FROM room_members WHERE room_name = ? AND username = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, roomName);
            ps.setString(2, username);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("removeMember failed ({}, {})", roomName, username, e);
        }
    }

    public List<String> getMembers(String roomName) {
        List<String> members = new ArrayList<>();
        String sql = "SELECT username FROM room_members WHERE room_name = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, roomName);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) members.add(rs.getString("username"));
        } catch (SQLException e) {
            LOG.error("getMembers failed for {}", roomName, e);
        }
        return members;
    }
}
