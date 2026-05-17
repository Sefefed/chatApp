package com.nexuschat.client;

import com.nexuschat.client.services.PacketDispatcher;
import com.nexuschat.shared.constants.NetworkConstants;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.Packet;
import com.nexuschat.shared.protocols.PacketSerializer;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Singleton that manages the TCP connection to the server.
 *
 * <p>Runs a dedicated reader thread that continuously reads incoming JSON
 * packets and dispatches them to the {@link PacketDispatcher}. Outbound
 * packets are written synchronously from whatever thread calls
 * {@link #sendPacket(Packet)}.
 *
 * <p>Implements automatic reconnection with exponential back-off.
 */
public class NetworkClient {

    private static final Logger LOG = LoggerFactory.getLogger(NetworkClient.class);

    // ── Singleton ─────────────────────────────────────────────────────────────
    private static NetworkClient instance;

    public static synchronized NetworkClient getInstance() {
        if (instance == null) instance = new NetworkClient();
        return instance;
    }

    // ── State ─────────────────────────────────────────────────────────────────
    private Socket         socket;
    private BufferedReader reader;
    private PrintWriter    writer;

    private final AtomicBoolean  connected        = new AtomicBoolean(false);
    private final AtomicBoolean  reconnecting     = new AtomicBoolean(false);
    private final AtomicInteger  reconnectAttempt = new AtomicInteger(0);

    private final ExecutorService          readerExecutor    = Executors.newSingleThreadExecutor(
            r -> new Thread(r, "net-reader"));
    private final ScheduledExecutorService heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(
            r -> new Thread(r, "net-heartbeat"));

    private final PacketDispatcher dispatcher = PacketDispatcher.getInstance();

    private String host = NetworkConstants.DEFAULT_HOST;
    private int    port = NetworkConstants.DEFAULT_PORT;

    private NetworkClient() {}

    // ── Connect / Disconnect ──────────────────────────────────────────────────

    public boolean connect(String host, int port) {
        this.host = host;
        this.port = port;
        return doConnect();
    }

    private boolean doConnect() {
        try {
            socket = new Socket(host, port);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            connected.set(true);
            reconnectAttempt.set(0);
            startReaderThread();
            startHeartbeat();
            LOG.info("Connected to {}:{}", host, port);
            return true;
        } catch (IOException e) {
            LOG.error("Connection failed: {}", e.getMessage());
            connected.set(false);
            return false;
        }
    }

    public void disconnect() {
        connected.set(false);
        heartbeatExecutor.shutdownNow();
        readerExecutor.shutdownNow();
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        LOG.info("Disconnected from server");
    }

    public boolean isConnected() {
        return connected.get() && socket != null && !socket.isClosed();
    }

    // ── Send ──────────────────────────────────────────────────────────────────

    public synchronized void sendPacket(Packet packet) {
        if (!isConnected()) {
            LOG.warn("Cannot send packet — not connected");
            return;
        }
        writer.println(PacketSerializer.serialize(packet));
    }

    // ── Reader thread ─────────────────────────────────────────────────────────

    private void startReaderThread() {
        readerExecutor.submit(() -> {
            try {
                String line;
                while (connected.get() && (line = reader.readLine()) != null) {
                    final String json = line.trim();
                    if (json.isEmpty()) continue;
                    
                    try {
                        LOG.info("Received raw packet: {}", json);
                        Packet packet = PacketSerializer.deserialize(json);
                        LOG.info("Successfully deserialized packet type: {}", packet.getType());
                        // Dispatch on the JavaFX thread so controllers can update UI directly
                        Platform.runLater(() -> {
                            try {
                                dispatcher.dispatch(packet);
                                LOG.info("Dispatched packet type: {}", packet.getType());
                            } catch (Exception e) {
                                LOG.error("Error dispatching packet: {}", packet.getType(), e);
                            }
                        });
                    } catch (Exception e) {
                        LOG.error("Failed to parse packet: {}", json, e);
                        LOG.error("Exception details: ", e);
                        // Don't disconnect on parse errors - just skip the packet
                    }
                }
            } catch (IOException e) {
                if (connected.get()) {
                    LOG.warn("Connection lost: {}", e.getMessage());
                    connected.set(false);
                    scheduleReconnect();
                }
            } finally {
                LOG.info("Reader thread exiting");
            }
        });
    }

    // ── Heartbeat ─────────────────────────────────────────────────────────────

    private void startHeartbeat() {
        heartbeatExecutor.scheduleAtFixedRate(() -> {
            if (isConnected()) {
                sendPacket(new Packet(PacketType.HEARTBEAT));
            }
        }, NetworkConstants.HEARTBEAT_INTERVAL_MS,
           NetworkConstants.HEARTBEAT_INTERVAL_MS,
           TimeUnit.MILLISECONDS);
    }

    // ── Auto-reconnect ────────────────────────────────────────────────────────

    private void scheduleReconnect() {
        if (reconnecting.getAndSet(true)) return;
        int attempt = reconnectAttempt.incrementAndGet();
        if (attempt > NetworkConstants.MAX_RECONNECT_ATTEMPTS) {
            LOG.error("Max reconnect attempts reached. Giving up.");
            reconnecting.set(false);
            return;
        }

        long delay = NetworkConstants.RECONNECT_DELAY_MS * attempt;
        LOG.info("Reconnecting in {}ms (attempt {}/{})", delay, attempt,
                 NetworkConstants.MAX_RECONNECT_ATTEMPTS);

        Executors.newSingleThreadScheduledExecutor().schedule(() -> {
            reconnecting.set(false);
            if (!doConnect()) {
                scheduleReconnect();
            }
        }, delay, TimeUnit.MILLISECONDS);
    }
}
