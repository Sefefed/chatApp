package com.nexuschat.server;

import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.enums.UserStatus;
import com.nexuschat.shared.packets.*;
import com.nexuschat.shared.protocols.PacketSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Handles all I/O for a single connected client on its own thread.
 * Reads JSON packets line-by-line and dispatches them to the right handler.
 */
public class ClientHandler implements Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(ClientHandler.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final Socket         socket;
    private final ClientRegistry registry;
    private final RoomService    roomService;
    private final AuthManager    authManager;
    private final MessageRouter  router;

    private BufferedReader reader;
    private PrintWriter    writer;

    private String  username;
    private String  sessionToken;
    private boolean authenticated = false;
    private volatile long lastHeartbeat = System.currentTimeMillis();

    public ClientHandler(Socket socket, ClientRegistry registry, RoomService roomService) {
        this.socket      = socket;
        this.registry    = registry;
        this.roomService = roomService;
        this.authManager = new AuthManager();
        this.router      = new MessageRouter(registry, roomService);
    }

    // ── Runnable ──────────────────────────────────────────────────────────────

    @Override
    public void run() {
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

            String line;
            while ((line = reader.readLine()) != null) {
                handleRawPacket(line);
            }
        } catch (IOException e) {
            LOG.debug("Client disconnected: {}",
                    username != null ? username : socket.getRemoteSocketAddress());
        } finally {
            disconnect();
        }
    }

    // ── Dispatch ──────────────────────────────────────────────────────────────

    private void handleRawPacket(String json) {
        try {
            LOG.info("Received raw packet from {}: {}", 
                    username != null ? username : socket.getRemoteSocketAddress(), json);
            Packet packet = PacketSerializer.deserialize(json);
            PacketType type = packet.getType();
            LOG.info("Deserialized packet type: {}", type);

            if (!authenticated && type != PacketType.LOGIN && type != PacketType.REGISTER) {
                LOG.warn("Unauthenticated client attempted to send packet type: {}", type);
                sendPacket(new ErrorPacket(401, "Not authenticated"));
                return;
            }

            switch (type) {
                case LOGIN            -> handleLogin((AuthPacket) packet);
                case REGISTER         -> handleRegister((AuthPacket) packet);
                case LOGOUT           -> disconnect();
                case MESSAGE          -> router.routeMessage((MessagePacket) packet, this);
                case MESSAGE_EDIT     -> router.routeEdit((MessagePacket) packet, this);
                case MESSAGE_DELETE   -> router.routeDelete((MessagePacket) packet, this);
                case MESSAGE_REACTION -> router.routeReaction((MessagePacket) packet, this);
                case TYPING_START,
                     TYPING_STOP      -> router.routeTyping((TypingPacket) packet, this);
                case ROOM_CREATE      -> roomService.createRoom((RoomPacket) packet, this);
                case ROOM_JOIN        -> roomService.joinRoom((RoomPacket) packet, this);
                case ROOM_LEAVE       -> roomService.leaveRoom((RoomPacket) packet, this);
                case ROOM_LIST        -> roomService.listRooms(this);
                case ROOM_INVITE      -> roomService.inviteUser((RoomPacket) packet, this);
                case HEARTBEAT        -> handleHeartbeat();
                case FILE_UPLOAD_REQUEST,
                     FILE_UPLOAD_CHUNK,
                     FILE_UPLOAD_COMPLETE -> router.routeFile((FilePacket) packet, this);
                default               -> LOG.warn("Unhandled packet type: {}", type);
            }
        } catch (Exception e) {
            LOG.error("Error processing packet from {}: {}", username, json, e);
            sendPacket(new ErrorPacket(500, "Internal server error"));
        }
    }

    // ── Auth ──────────────────────────────────────────────────────────────────

    private void handleLogin(AuthPacket packet) {
        LOG.info("=== Processing LOGIN request for user: {} ===", packet.getUsername());
        AuthManager.AuthResult result = authManager.login(packet.getUsername(), packet.getPassword());
        
        if (result.success()) {
            this.username      = packet.getUsername();
            this.sessionToken  = result.token();
            this.authenticated = true;
            registry.register(username, this);

            AuthPacket response = new AuthPacket(PacketType.LOGIN_SUCCESS);
            response.setUsername(username);
            response.setToken(sessionToken);
            response.setMessage("Welcome back, " + username + "!");
            
            LOG.info("Login successful for user: {}, sending LOGIN_SUCCESS packet", username);
            LOG.info("Response packet: type={}, username={}, token={}", 
                    response.getType(), response.getUsername(), response.getToken());
            sendPacket(response);
            LOG.info("LOGIN_SUCCESS packet sent to client");

            broadcastPresence(UserStatus.ONLINE);
            roomService.listRooms(this);
            LOG.info("User logged in successfully: {}", username);
        } else {
            LOG.warn("Login failed for user: {} - {}", packet.getUsername(), result.reason());
            AuthPacket response = new AuthPacket(PacketType.LOGIN_FAILURE);
            response.setMessage(result.reason());
            sendPacket(response);
            LOG.info("LOGIN_FAILURE packet sent to client");
        }
    }

    private void handleRegister(AuthPacket packet) {
        AuthManager.AuthResult result = authManager.register(packet.getUsername(), packet.getPassword());
        if (result.success()) {
            AuthPacket response = new AuthPacket(PacketType.REGISTER_SUCCESS);
            response.setMessage("Account created. You can now sign in.");
            sendPacket(response);
        } else {
            AuthPacket response = new AuthPacket(PacketType.REGISTER_FAILURE);
            response.setMessage(result.reason());
            sendPacket(response);
        }
    }

    private void handleHeartbeat() {
        lastHeartbeat = System.currentTimeMillis();
        sendPacket(new Packet(PacketType.HEARTBEAT_ACK));
    }

    // ── Presence ──────────────────────────────────────────────────────────────

    private void broadcastPresence(UserStatus status) {
        PresencePacket p = new PresencePacket(
                status == UserStatus.ONLINE ? PacketType.USER_ONLINE : PacketType.USER_OFFLINE);
        p.setUsername(username);
        p.setStatus(status);
        p.setLastSeen(LocalDateTime.now().format(FMT));
        router.broadcast(p, this);
    }

    // ── Disconnect ────────────────────────────────────────────────────────────

    public void disconnect() {
        if (authenticated && username != null) {
            registry.unregister(username);
            authManager.logout(username, sessionToken);
            broadcastPresence(UserStatus.OFFLINE);
        }
        try { socket.close(); } catch (IOException ignored) {}
    }

    // ── Send ──────────────────────────────────────────────────────────────────

    public synchronized void sendPacket(Packet packet) {
        if (writer != null && !socket.isClosed()) {
            String json = PacketSerializer.serialize(packet);
            LOG.info("Sending packet to client {}: type={}, json={}", 
                    username != null ? username : "unknown", packet.getType(), json);
            writer.println(json);
            writer.flush();
            LOG.info("Packet sent and flushed");
        } else {
            LOG.warn("Cannot send packet - socket closed or writer null");
        }
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public String  getUsername()      { return username; }
    public boolean isAuthenticated()  { return authenticated; }
    public long    getLastHeartbeat() { return lastHeartbeat; }
    public Socket  getSocket()        { return socket; }
}
