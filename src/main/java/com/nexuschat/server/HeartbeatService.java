package com.nexuschat.server;

import com.nexuschat.shared.constants.NetworkConstants;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.Packet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Periodically pings all connected clients and disconnects any that have
 * not responded within the timeout window.
 */
public class HeartbeatService {

    private static final Logger LOG = LoggerFactory.getLogger(HeartbeatService.class);

    private final ClientRegistry          registry;
    private final ScheduledExecutorService scheduler;

    public HeartbeatService(ClientRegistry registry) {
        this.registry  = registry;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "heartbeat");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        scheduler.scheduleAtFixedRate(
                this::tick,
                NetworkConstants.HEARTBEAT_INTERVAL_MS,
                NetworkConstants.HEARTBEAT_INTERVAL_MS,
                TimeUnit.MILLISECONDS
        );
        LOG.info("Heartbeat service started (interval={}ms, timeout={}ms)",
                NetworkConstants.HEARTBEAT_INTERVAL_MS,
                NetworkConstants.CONNECTION_TIMEOUT_MS);
    }

    public void stop() {
        scheduler.shutdownNow();
    }

    private void tick() {
        long   now  = System.currentTimeMillis();
        Packet ping = new Packet(PacketType.HEARTBEAT);

        for (ClientHandler client : registry.allClients()) {
            if (now - client.getLastHeartbeat() > NetworkConstants.CONNECTION_TIMEOUT_MS) {
                LOG.warn("Client {} timed out — disconnecting", client.getUsername());
                client.disconnect();
            } else {
                client.sendPacket(ping);
            }
        }
    }
}
