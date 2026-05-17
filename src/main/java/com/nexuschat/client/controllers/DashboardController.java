package com.nexuschat.client.controllers;

import com.nexuschat.client.NetworkClient;
import com.nexuschat.client.models.ChatMessage;
import com.nexuschat.client.models.UserSession;
import com.nexuschat.client.services.NotificationService;
import com.nexuschat.client.services.PacketDispatcher;
import com.nexuschat.client.utils.MessageCellFactory;
import com.nexuschat.shared.constants.AppConstants;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.*;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Main dashboard controller — manages the room list, chat area,
 * user list, and message input.
 */
public class DashboardController {

    private static final Logger LOG = LoggerFactory.getLogger(DashboardController.class);

    // ── FXML bindings ─────────────────────────────────────────────────────────
    @FXML
    private Label usernameLabel;
    @FXML
    private ListView<String> roomListView;
    @FXML
    private ListView<String> userListView;
    @FXML
    private ListView<String> memberListView;
    @FXML
    private ListView<String> pinnedListView;
    @FXML
    public ListView<ChatMessage> chatListView;
    @FXML
    public TextArea messageInput;
    @FXML
    private Button sendButton;
    @FXML
    private Label currentRoomLabel;
    @FXML
    private Label typingIndicator;
    @FXML
    private TextField searchField;
    @FXML
    private Button newRoomButton;
    @FXML
    private Button settingsButton;
    @FXML
    private Label connectionStatus;
    @FXML
    private Button emojiButton;
    @FXML
    private Button attachButton;
    @FXML
    public StackPane overlayPane;

    // ── State ─────────────────────────────────────────────────────────────────
    private final ObservableList<String> rooms = FXCollections.observableArrayList();
    private final ObservableList<String> users = FXCollections.observableArrayList();
    private final ObservableList<ChatMessage> messages = FXCollections.observableArrayList();

    private String currentRoom = AppConstants.GLOBAL_ROOM;

    // Typing animation
    private javafx.animation.Timeline typingTimeline;

    // ── Init ──────────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        UserSession session = UserSession.getInstance();
        usernameLabel.setText(session.getUsername());
        currentRoomLabel.setText("# " + currentRoom);
        session.setCurrentRoom(currentRoom);

        roomListView.setItems(rooms);
        userListView.setItems(users);
        chatListView.setItems(messages);
        chatListView.setCellFactory(new MessageCellFactory(session.getUsername()));

        // Register packet listeners
        PacketDispatcher d = PacketDispatcher.getInstance();
        d.register(PacketType.MESSAGE, this::onMessage);
        d.register(PacketType.MESSAGE_EDIT, this::onMessageEdit);
        d.register(PacketType.MESSAGE_DELETE, this::onMessageDelete);
        d.register(PacketType.MESSAGE_REACTION, this::onMessageReaction);
        d.register(PacketType.TYPING_START, this::onTypingStart);
        d.register(PacketType.TYPING_STOP, this::onTypingStop);
        d.register(PacketType.USER_ONLINE, this::onUserOnline);
        d.register(PacketType.USER_OFFLINE, this::onUserOffline);
        d.register(PacketType.ROOM_LIST, this::onRoomList);
        d.register(PacketType.ROOM_JOIN, this::onRoomJoin);
        d.register(PacketType.ROOM_LEAVE, this::onRoomLeave);
        d.register(PacketType.ROOM_INVITE, this::onRoomInvite);
        d.register(PacketType.HEARTBEAT_ACK, p -> updateConnectionStatus(true));
        d.register(PacketType.ERROR, this::onError);

        // Room selection
        roomListView.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, newRoom) -> {
                    if (newRoom != null)
                        switchRoom(newRoom);
                });

        // Send on Enter (Shift+Enter for newline)
        messageInput.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER && !e.isShiftDown()) {
                e.consume();
                handleSend();
            }
        });

        // Typing indicator
        messageInput.textProperty().addListener((obs, old, text) -> {
            if (!text.isEmpty() && old.isEmpty())
                sendTypingStart();
            if (text.isEmpty() && !old.isEmpty())
                sendTypingStop();
        });

        // Typing indicator animation (dots)
        typingTimeline = new javafx.animation.Timeline();
        typingTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        javafx.animation.KeyFrame kf = new javafx.animation.KeyFrame(javafx.util.Duration.millis(400), e -> {
            String t = typingIndicator.getText();
            if (t.endsWith("..."))
                typingIndicator.setText(t.replace("...", ""));
            else
                typingIndicator.setText(t + ".");
        });
        typingTimeline.getKeyFrames().add(kf);

        // Search
        searchField.setOnAction(e -> handleSearch());

        updateConnectionStatus(NetworkClient.getInstance().isConnected());
    }

    // ── Send message ──────────────────────────────────────────────────────────

    @FXML
    private void handleSend() {
        String text = messageInput.getText().trim();
        if (text.isEmpty())
            return;
        MessagePacket packet = new MessagePacket(PacketType.MESSAGE);
        packet.setSender(UserSession.getInstance().getUsername());
        packet.setRoom(currentRoom);
        packet.setContent(text);
        NetworkClient.getInstance().sendPacket(packet);

        // Optimistic local display
        long tempId = System.currentTimeMillis();
        ChatMessage local = new ChatMessage(
                tempId,
                UserSession.getInstance().getUsername(),
                text,
                packet.getTimestamp());
        local.setStatus(com.nexuschat.shared.enums.MessageStatus.SENDING);
        messages.add(local);
        scrollToBottom();
        messageInput.clear();
        sendTypingStop();
    }

    // ── Room management ───────────────────────────────────────────────────────

    @FXML
    private void handleNewRoom() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Create Room");
        dialog.setHeaderText("Enter a name for the new room:");
        dialog.setContentText("Room name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) {
                RoomPacket packet = new RoomPacket(PacketType.ROOM_CREATE);
                packet.setRoomName(name.trim());
                packet.setRequester(UserSession.getInstance().getUsername());
                NetworkClient.getInstance().sendPacket(packet);
            }
        });
    }

    @FXML
    private void handleSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/settings.fxml"));
            Scene scene = new Scene(loader.load(), 500, 400);
            scene.getStylesheets().add(
                    Objects.requireNonNull(getClass().getResource("/styles/dark-theme.css")).toExternalForm());
            Stage stage = new Stage();
            stage.setTitle("Settings");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            LOG.error("Failed to open settings", e);
        }
    }

    // ── Search ────────────────────────────────────────────────────────────────

    @FXML
    void handleSearch() {
        String keyword = searchField.getText().trim().toLowerCase();
        if (keyword.isEmpty()) {
            chatListView.setItems(messages);
            return;
        }
        ObservableList<ChatMessage> filtered = FXCollections.observableArrayList();
        for (ChatMessage m : messages) {
            if (m.getContent().toLowerCase().contains(keyword) ||
                    m.getSender().toLowerCase().contains(keyword)) {
                filtered.add(m);
            }
        }
        chatListView.setItems(filtered);
    }

    // ── Packet handlers ───────────────────────────────────────────────────────

    private void onMessage(Packet raw) {
        MessagePacket p = (MessagePacket) raw;
        if (!p.getRoom().equals(currentRoom)) {
            // Notify about message in another room
            NotificationService.getInstance().showInfo(
                    p.getSender() + " in #" + p.getRoom() + ": " + truncate(p.getContent(), 40));
            return;
        }
        ChatMessage msg = new ChatMessage(p.getMessageId(), p.getSender(), p.getContent(), p.getTimestamp());
        messages.add(msg);
        scrollToBottom();

        // Mention detection
        if (p.getContent().contains("@" + UserSession.getInstance().getUsername())) {
            NotificationService.getInstance().showMention(p.getSender() + " mentioned you");
        }
    }

    private void onMessageEdit(Packet raw) {
        MessagePacket p = (MessagePacket) raw;
        messages.stream()
                .filter(m -> m.getMessageId() == p.getMessageId())
                .findFirst()
                .ifPresent(m -> {
                    m.setContent(p.getContent() + " (edited)");
                    m.setEdited(true);
                    chatListView.refresh();
                });
    }

    private void onMessageDelete(Packet raw) {
        MessagePacket p = (MessagePacket) raw;
        messages.removeIf(m -> m.getMessageId() == p.getMessageId());
    }

    private void onMessageReaction(Packet raw) {
        MessagePacket p = (MessagePacket) raw;
        messages.stream()
                .filter(m -> m.getMessageId() == p.getMessageId())
                .findFirst()
                .ifPresent(m -> {
                    m.setReaction(p.getReaction());
                    chatListView.refresh();
                });
    }

    private void onTypingStart(Packet raw) {
        TypingPacket p = (TypingPacket) raw;
        if (p.getRoom().equals(currentRoom)) {
            typingIndicator.setText(p.getUsername() + " is typing");
            typingIndicator.setVisible(true);
            typingTimeline.playFromStart();
        }
    }

    private void onTypingStop(Packet raw) {
        typingTimeline.stop();
        typingIndicator.setVisible(false);
        typingIndicator.setText("");
    }

    private void onUserOnline(Packet raw) {
        PresencePacket p = (PresencePacket) raw;
        if (!users.contains(p.getUsername())) {
            users.add(p.getUsername());
        }
    }

    private void onUserOffline(Packet raw) {
        PresencePacket p = (PresencePacket) raw;
        users.remove(p.getUsername());
    }

    private void onRoomList(Packet raw) {
        RoomPacket p = (RoomPacket) raw;
        List<String> list = p.getRooms();
        if (list != null) {
            rooms.setAll(list);
            if (!rooms.isEmpty() && roomListView.getSelectionModel().isEmpty()) {
                roomListView.getSelectionModel().select(AppConstants.GLOBAL_ROOM);
            }
        }
    }

    private void onRoomJoin(Packet raw) {
        RoomPacket p = (RoomPacket) raw;
        if (!rooms.contains(p.getRoomName())) {
            rooms.add(p.getRoomName());
        }
        if (p.getMembers() != null) {
            users.setAll(p.getMembers());
        }
    }

    private void onRoomLeave(Packet raw) {
        RoomPacket p = (RoomPacket) raw;
        if (p.getRequester() != null) {
            users.remove(p.getRequester());
        }
    }

    private void onRoomInvite(Packet raw) {
        RoomPacket p = (RoomPacket) raw;
        NotificationService.getInstance().showInfo(
                p.getRequester() + " invited you to #" + p.getRoomName());
        if (!rooms.contains(p.getRoomName())) {
            rooms.add(p.getRoomName());
        }
    }

    private void onError(Packet raw) {
        ErrorPacket p = (ErrorPacket) raw;
        NotificationService.getInstance().showError(p.getMessage());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void switchRoom(String room) {
        currentRoom = room;
        currentRoomLabel.setText("# " + room);
        UserSession.getInstance().setCurrentRoom(room);
        messages.clear();

        RoomPacket join = new RoomPacket(PacketType.ROOM_JOIN);
        join.setRoomName(room);
        join.setRequester(UserSession.getInstance().getUsername());
        NetworkClient.getInstance().sendPacket(join);
    }

    private void sendTypingStart() {
        TypingPacket p = new TypingPacket(PacketType.TYPING_START);
        p.setUsername(UserSession.getInstance().getUsername());
        p.setRoom(currentRoom);
        NetworkClient.getInstance().sendPacket(p);
    }

    private void sendTypingStop() {
        TypingPacket p = new TypingPacket(PacketType.TYPING_STOP);
        p.setUsername(UserSession.getInstance().getUsername());
        p.setRoom(currentRoom);
        NetworkClient.getInstance().sendPacket(p);
    }

    private void scrollToBottom() {
        if (!messages.isEmpty()) {
            chatListView.scrollTo(messages.size() - 1);
        }
    }

    private void updateConnectionStatus(boolean online) {
        connectionStatus.setText(online ? "[ON] Connected" : "[OFF] Disconnected");
        connectionStatus.setStyle(online
                ? "-fx-text-fill: #69db7c;"
                : "-fx-text-fill: #ff6b6b;");
    }

    // ── UI popups: emoji picker and file upload ─────────────────────────────

    @FXML
    private void handleEmoji() {
        try {
            if (overlayPane.getChildren().isEmpty()) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/components/emoji_picker.fxml"));
                Region node = loader.load();
                overlayPane.getChildren().add(node);
                node.setMouseTransparent(false);
                // pass controller references if needed
                EmojiPickerController c = loader.getController();
                c.setDashboard(this);
            } else {
                overlayPane.getChildren().clear();
            }
        } catch (IOException e) {
            LOG.error("Failed to open emoji picker", e);
        }
    }

    @FXML
    private void handleAttach() {
        try {
            if (overlayPane.getChildren().isEmpty()) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/components/file_upload_pane.fxml"));
                Region node = loader.load();
                overlayPane.getChildren().add(node);
                node.setMouseTransparent(false);
                FileUploadController c = loader.getController();
                c.setDashboard(this);
            } else {
                overlayPane.getChildren().clear();
            }
        } catch (IOException e) {
            LOG.error("Failed to open file upload", e);
        }
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
