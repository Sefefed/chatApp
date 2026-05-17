package com.nexuschat.server;

import com.nexuschat.server.database.DatabaseManager;
import com.nexuschat.server.database.MessageRepository;
import com.nexuschat.server.database.RoomRepository;
import com.nexuschat.shared.constants.AppConstants;
import com.nexuschat.shared.enums.MessageStatus;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages chat rooms and their membership.
 *
 * In-memory map is the source of truth for live sessions.
 * When the database is available, rooms and memberships are also persisted,
 * and message history is sent to a client when they join a room.
 */
public class RoomService {

    private static final Logger LOG = LoggerFactory.getLogger(RoomService.class);

    /** How many historical messages to send on room join. */
    private static final int HISTORY_LIMIT = 50;

    /** roomName → set of currently online member usernames */
    private final ConcurrentHashMap<String, Set<String>> rooms = new ConcurrentHashMap<>();

    private final ClientRegistry    registry;
    private final RoomRepository    roomRepo;
    private final MessageRepository msgRepo;
    private final boolean           dbAvailable;

    public RoomService(ClientRegistry registry) {
        this.registry     = registry;
        this.roomRepo     = new RoomRepository();
        this.msgRepo      = new MessageRepository();
        this.dbAvailable  = DatabaseManager.getInstance().isAvailable();

        // Always have General in memory
        rooms.put(AppConstants.GLOBAL_ROOM, ConcurrentHashMap.newKeySet());

        // Load any extra rooms that were persisted previously
        if (dbAvailable) {
            for (String name : roomRepo.getAllRoomNames()) {
                rooms.putIfAbsent(name, ConcurrentHashMap.newKeySet());
            }
            LOG.info("RoomService: loaded {} room(s) from database", rooms.size());
        } else {
            LOG.warn("RoomService: database unavailable — rooms will not be persisted");
        }
    }

    // ── Create ────────────────────────────────────────────────────────────────

    public void createRoom(RoomPacket packet, ClientHandler requester) {
        String name = packet.getRoomName();
        if (name == null || name.isBlank()) {
            requester.sendPacket(new ErrorPacket(400, "Room name cannot be empty"));
            return;
        }
        if (rooms.containsKey(name)) {
            requester.sendPacket(new ErrorPacket(409, "Room already exists: " + name));
            return;
        }

        Set<String> members = ConcurrentHashMap.newKeySet();
        members.add(requester.getUsername());
        rooms.put(name, members);

        if (dbAvailable) {
            roomRepo.createRoom(name, packet.getDescription(), requester.getUsername());
            roomRepo.addMember(name, requester.getUsername());
        }

        RoomPacket response = new RoomPacket(PacketType.ROOM_CREATE);
        response.setRoomName(name);
        response.setRequester(requester.getUsername());
        requester.sendPacket(response);
        LOG.info("Room created: {} by {}", name, requester.getUsername());
    }

    // ── Join ──────────────────────────────────────────────────────────────────

    public void joinRoom(RoomPacket packet, ClientHandler requester) {
        String name = packet.getRoomName();
        Set<String> members = rooms.get(name);
        if (members == null) {
            requester.sendPacket(new ErrorPacket(404, "Room not found: " + name));
            return;
        }

        members.add(requester.getUsername());
        if (dbAvailable) roomRepo.addMember(name, requester.getUsername());

        // Send current member list to the joiner
        RoomPacket response = new RoomPacket(PacketType.ROOM_JOIN);
        response.setRoomName(name);
        response.setMembers(new ArrayList<>(members));
        requester.sendPacket(response);

        // Send message history to the joiner
        sendHistory(name, requester);

        // Notify existing members that someone joined
        RoomPacket notify = new RoomPacket(PacketType.ROOM_JOIN);
        notify.setRoomName(name);
        notify.setRequester(requester.getUsername());
        broadcastToRoom(name, notify, requester);

        LOG.info("{} joined room {}", requester.getUsername(), name);
    }

    // ── Leave ─────────────────────────────────────────────────────────────────

    public void leaveRoom(RoomPacket packet, ClientHandler requester) {
        String name = packet.getRoomName();
        Set<String> members = rooms.get(name);
        if (members != null) members.remove(requester.getUsername());
        if (dbAvailable) roomRepo.removeMember(name, requester.getUsername());

        RoomPacket notify = new RoomPacket(PacketType.ROOM_LEAVE);
        notify.setRoomName(name);
        notify.setRequester(requester.getUsername());
        broadcastToRoom(name, notify, null);
        LOG.info("{} left room {}", requester.getUsername(), name);
    }

    // ── List ──────────────────────────────────────────────────────────────────

    public void listRooms(ClientHandler requester) {
        // Auto-add to General
        rooms.get(AppConstants.GLOBAL_ROOM).add(requester.getUsername());
        if (dbAvailable) roomRepo.addMember(AppConstants.GLOBAL_ROOM, requester.getUsername());

        RoomPacket response = new RoomPacket(PacketType.ROOM_LIST);
        response.setRooms(new ArrayList<>(rooms.keySet()));
        requester.sendPacket(response);
    }

    // ── Invite ────────────────────────────────────────────────────────────────

    public void inviteUser(RoomPacket packet, ClientHandler requester) {
        String room    = packet.getRoomName();
        String invitee = packet.getInvitedUser();
        Set<String> members = rooms.get(room);
        if (members == null) {
            requester.sendPacket(new ErrorPacket(404, "Room not found: " + room));
            return;
        }
        members.add(invitee);
        if (dbAvailable) roomRepo.addMember(room, invitee);

        ClientHandler inviteeHandler = registry.get(invitee);
        if (inviteeHandler != null) {
            RoomPacket notify = new RoomPacket(PacketType.ROOM_INVITE);
            notify.setRoomName(room);
            notify.setRequester(requester.getUsername());
            inviteeHandler.sendPacket(notify);
        }
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public Set<String> getMembers(String roomName) {
        return rooms.getOrDefault(roomName, Collections.emptySet());
    }

    public boolean roomExists(String roomName) {
        return rooms.containsKey(roomName);
    }

    // ── History delivery ──────────────────────────────────────────────────────

    /**
     * Fetches the last {@value HISTORY_LIMIT} messages for the room from the
     * database and sends each one to the requester as a MESSAGE packet.
     * Does nothing when the database is unavailable.
     */
    private void sendHistory(String room, ClientHandler requester) {
        if (!dbAvailable) return;

        List<MessageRecord> history = msgRepo.getHistory(room, HISTORY_LIMIT);
        if (history.isEmpty()) return;

        for (MessageRecord rec : history) {
            MessagePacket mp = new MessagePacket(PacketType.MESSAGE);
            mp.setMessageId(rec.id());
            mp.setSender(rec.sender());
            mp.setRoom(rec.room());
            mp.setContent(rec.content());
            mp.setEdited(rec.edited());
            mp.setStatus(MessageStatus.READ);
            // Reuse the stored timestamp
            mp.setTimestamp(rec.sentAt());
            requester.sendPacket(mp);
        }
        LOG.debug("Sent {} history messages for room {} to {}", history.size(), room, requester.getUsername());
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private void broadcastToRoom(String room, Packet packet, ClientHandler exclude) {
        for (String member : rooms.getOrDefault(room, Collections.emptySet())) {
            ClientHandler h = registry.get(member);
            if (h != null && h != exclude) h.sendPacket(packet);
        }
    }
}
