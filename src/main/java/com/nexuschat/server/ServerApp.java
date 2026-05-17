package com.nexuschat.server;

import com.nexuschat.server.database.SchemaInitializer;
import com.nexuschat.shared.constants.NetworkConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point for the NexusChat server.
 *
 * Start with:  ./gradlew runServer
 * Or pass a custom port as the first argument.
 */
public class ServerApp {

    private static final Logger LOG = LoggerFactory.getLogger(ServerApp.class);

    private final int             port;
    private final ExecutorService threadPool;
    private final ClientRegistry  registry;
    private final RoomService     roomService;
    private final HeartbeatService heartbeat;

    private volatile boolean running = false;

    public ServerApp(int port) {
        this.port        = port;
        this.threadPool  = Executors.newFixedThreadPool(NetworkConstants.SERVER_THREAD_POOL_SIZE);
        this.registry    = new ClientRegistry();
        this.roomService = new RoomService(registry);
        this.heartbeat   = new HeartbeatService(registry);
    }

    public void start() {
        running = true;

        // Auto-create tables if they don't exist yet
        new SchemaInitializer().initialize();

        heartbeat.start();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            LOG.info("===========================================");
            LOG.info("   NexusChat Server  -  port {}", port);
            LOG.info("===========================================");

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    LOG.info("New connection from {}", clientSocket.getRemoteSocketAddress());
                    threadPool.submit(new ClientHandler(clientSocket, registry, roomService));
                } catch (IOException e) {
                    if (running) LOG.error("Error accepting connection", e);
                }
            }
        } catch (IOException e) {
            LOG.error("Could not start server on port {}", port, e);
        } finally {
            shutdown();
        }
    }

    public void stop() { running = false; }

    private void shutdown() {
        heartbeat.stop();
        threadPool.shutdownNow();
        LOG.info("Server shut down.");
    }

    public static void main(String[] args) {
        int port = NetworkConstants.DEFAULT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); }
            catch (NumberFormatException ignored) {}
        }
        new ServerApp(port).start();
    }
}
