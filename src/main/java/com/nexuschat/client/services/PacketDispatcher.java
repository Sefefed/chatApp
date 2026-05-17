package com.nexuschat.client.services;

import com.nexuschat.shared.packets.Packet;
import com.nexuschat.shared.enums.PacketType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Event-bus style dispatcher that routes incoming {@link Packet}s to
 * registered listener callbacks.
 *
 * <p>Controllers register themselves for the packet types they care about.
 * The dispatcher is always called on the JavaFX Application Thread (guaranteed
 * by {@link com.nexuschat.client.NetworkClient}).
 */
public class PacketDispatcher {

    private static final Logger LOG = LoggerFactory.getLogger(PacketDispatcher.class);

    private static PacketDispatcher instance;

    public static synchronized PacketDispatcher getInstance() {
        if (instance == null) instance = new PacketDispatcher();
        return instance;
    }

    /** type → list of listeners */
    private final Map<PacketType, List<Consumer<Packet>>> listeners = new ConcurrentHashMap<>();

    private PacketDispatcher() {}

    // ── Registration ──────────────────────────────────────────────────────────

    public void register(PacketType type, Consumer<Packet> listener) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(listener);
    }

    public void unregister(PacketType type, Consumer<Packet> listener) {
        List<Consumer<Packet>> list = listeners.get(type);
        if (list != null) list.remove(listener);
    }

    /** Remove all listeners — call when switching scenes. */
    public void clearAll() {
        listeners.clear();
    }

    // ── Dispatch ──────────────────────────────────────────────────────────────

    public void dispatch(Packet packet) {
        PacketType type = packet.getType();
        LOG.info("=== Dispatching packet type: {} ===", type);
        
        List<Consumer<Packet>> list = listeners.get(type);
        if (list == null || list.isEmpty()) {
            LOG.warn("No listeners registered for packet type: {}", type);
            return;
        }
        
        LOG.info("Found {} listener(s) for packet type: {}", list.size(), type);
        for (Consumer<Packet> listener : new ArrayList<>(list)) {
            try {
                LOG.info("Calling listener for packet type: {}", type);
                listener.accept(packet);
                LOG.info("Listener completed successfully for packet type: {}", type);
            } catch (Exception e) {
                LOG.error("Listener threw exception for type {}", type, e);
            }
        }
    }
}
