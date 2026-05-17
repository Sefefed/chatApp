package com.nexuschat.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry of all currently connected {@link ClientHandler}s,
 * keyed by username.
 */
public class ClientRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(ClientRegistry.class);

    /** username → handler */
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();

    /** Register a newly authenticated client. */
    public void register(String username, ClientHandler handler) {
        clients.put(username, handler);
        LOG.info("Registered client: {}", username);
    }

    /** Remove a client on disconnect. */
    public void unregister(String username) {
        clients.remove(username);
        LOG.info("Unregistered client: {}", username);
    }

    /** Look up a specific client by username. */
    public ClientHandler get(String username) {
        return clients.get(username);
    }

    /** Returns true if the user is currently connected. */
    public boolean isOnline(String username) {
        return clients.containsKey(username);
    }

    /** Snapshot of all currently connected handlers. */
    public Collection<ClientHandler> allClients() {
        return Collections.unmodifiableCollection(clients.values());
    }

    /** Number of connected clients. */
    public int size() {
        return clients.size();
    }

    /** All registered usernames. */
    public Collection<String> onlineUsernames() {
        return Collections.unmodifiableSet(clients.keySet());
    }
}
