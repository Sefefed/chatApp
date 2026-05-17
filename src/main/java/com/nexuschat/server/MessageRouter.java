package com.nexuschat.server;

import com.nexuschat.server.database.DatabaseManager;
import com.nexuschat.server.database.MessageRepository;
import com.nexuschat.shared.enums.MessageStatus;
import com.nexuschat.shared.packets.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Routes packets from a sender to the correct recipients and persists
 * messages to the database when available.
 *
 * Routing rules:
 *   - Room name starting with "dm_" → direct message between two users only.
 *   - Any other room name           → broadcast to all room members.
 */
public class MessageRouter {

    private static final Logger LOG = LoggerFactory.getLogger(MessageRouter.class);

    private final ClientRegistry    registry;
    private final RoomService       roomService;
    private final MessageRepository msgRepo;
    private final boolean           dbAvailable;

    public MessageRouter(ClientRegistry registry, RoomService roomService) {
        this.registry    = registry;
        this.roomService = roomService;
        this.msgRepo     = new MessageRepository();
        this.dbAvailable = DatabaseManager.getInstance().isAvailable();
        if (dbAvailable) LOG.info("MessageRouter: message persistence enabled");
        else             LOG.warn("MessageRouter: database unavailable — messages will not be persisted");
    }

    // ── New message ───────────────────────────────────────────────────────────

    public void routeMessage(MessagePacket packet, ClientHandler sender) {
        // Persist to DB
        if (dbAvailable) {
            long id = msgRepo.saveMessage(packet.getSender(), packet.getRoom(), packet.getContent());
            if (id > 0) packet.setMessageId(id);
        }
        packet.setStatus(MessageStatus.DELIVERED);
        deliverToRoom(packet.getRoom(), packet, sender);
        LOG.debug("Routed message from {} to room {}", sender.getUsername(), packet.getRoom());
    }

    // ── Edit ──────────────────────────────────────────────────────────────────

    public void routeEdit(MessagePacket packet, ClientHandler sender) {
        if (dbAvailable) msgRepo.editMessage(packet.getMessageId(), packet.getContent());
        packet.setEdited(true);
        deliverToRoom(packet.getRoom(), packet, sender);
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    public void routeDelete(MessagePacket packet, ClientHandler sender) {
        if (dbAvailable) msgRepo.deleteMessage(packet.getMessageId());
        deliverToRoom(packet.getRoom(), packet, sender);
    }

    // ── Reaction ──────────────────────────────────────────────────────────────

    public void routeReaction(MessagePacket packet, ClientHandler sender) {
        // Reactions are in-memory only for now; extend with a ReactionRepository if needed
        deliverToRoom(packet.getRoom(), packet, sender);
    }

    // ── Typing ────────────────────────────────────────────────────────────────

    public void routeTyping(TypingPacket packet, ClientHandler sender) {
        deliverToRoom(packet.getRoom(), packet, sender);
    }

    // ── File transfer ─────────────────────────────────────────────────────────

    public void routeFile(FilePacket packet, ClientHandler sender) {
        deliverToRoom(packet.getRoom(), packet, sender);
    }

    // ── Broadcast helpers ─────────────────────────────────────────────────────

    /** Send to every connected client except the sender. */
    public void broadcast(Packet packet, ClientHandler exclude) {
        for (ClientHandler client : registry.allClients()) {
            if (client != exclude) client.sendPacket(packet);
        }
    }

    /** Send to every connected client including the sender. */
    public void broadcastAll(Packet packet) {
        registry.allClients().forEach(c -> c.sendPacket(packet));
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private void deliverToRoom(String room, Packet packet, ClientHandler sender) {
        if (room == null) { LOG.warn("Packet has null room, dropping"); return; }

        Set<String> members = roomService.getMembers(room);
        if (members == null || members.isEmpty()) {
            // Unknown room — fall back to full broadcast
            broadcast(packet, null);
            return;
        }
        for (String member : members) {
            ClientHandler handler = registry.get(member);
            if (handler != null) handler.sendPacket(packet);
        }
    }
}
