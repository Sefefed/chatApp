package com.nexuschat.client.utils;

import com.nexuschat.client.models.ChatMessage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Callback;

/**
 * Custom cell factory that renders chat messages as styled chat bubbles.
 *
 * <p>
 * Messages sent by the current user appear on the right (blue bubble);
 * messages from others appear on the left (dark bubble).
 */
public class MessageCellFactory implements Callback<ListView<ChatMessage>, ListCell<ChatMessage>> {

    private final String currentUser;

    public MessageCellFactory(String currentUser) {
        this.currentUser = currentUser;
    }

    @Override
    public ListCell<ChatMessage> call(ListView<ChatMessage> listView) {
        return new ListCell<>() {
            @Override
            protected void updateItem(ChatMessage msg, boolean empty) {
                super.updateItem(msg, empty);
                if (empty || msg == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                boolean isMine = currentUser.equals(msg.getSender());

                // ── Sender label ──────────────────────────────────────────────
                Label senderLabel = new Label(msg.getSender());
                senderLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #adb5bd;");

                // ── Message text ──────────────────────────────────────────────
                Text contentText = new Text(msg.getContent());
                contentText.setFill(Color.WHITE);
                contentText.setWrappingWidth(340);

                TextFlow textFlow = new TextFlow(contentText);

                // ── Timestamp + edited marker ─────────────────────────────────
                String ts = msg.getTimestamp() != null
                        ? msg.getTimestamp().substring(11, 16) // HH:mm
                        : "";
                String editedMark = msg.isEdited() ? " ✎" : "";
                Label timeLabel = new Label(ts + editedMark);
                timeLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #868e96;");

                // ── Reaction ──────────────────────────────────────────────────
                Label reactionLabel = new Label(
                        msg.getReaction() != null ? msg.getReaction() : "");
                reactionLabel.setStyle("-fx-font-size: 14px; -fx-cursor: hand;");
                reactionLabel.setOnMouseClicked(ev -> {
                    // toggle a simple thumbs-up reaction as a quick action
                    String current = msg.getReaction();
                    String newReaction = "👍".equals(current) ? "" : "👍";
                    msg.setReaction(newReaction);
                    // send reaction packet
                    com.nexuschat.shared.packets.MessagePacket p = new com.nexuschat.shared.packets.MessagePacket(
                            com.nexuschat.shared.enums.PacketType.MESSAGE_REACTION);
                    p.setMessageId(msg.getMessageId());
                    p.setSender(currentUser);
                    p.setRoom(com.nexuschat.client.models.UserSession.getInstance().getCurrentRoom());
                    p.setReaction(newReaction);
                    com.nexuschat.client.NetworkClient.getInstance().sendPacket(p);
                });

                // ── Bubble ────────────────────────────────────────────────────
                // ── Delivery status indicator ─────────────────────────────────
                Label statusLabel = new Label();
                switch (msg.getStatus()) {
                    case SENDING -> statusLabel.setText("⏳");
                    case SENT -> statusLabel.setText("✓");
                    case DELIVERED -> statusLabel.setText("✓✓");
                    case READ -> statusLabel.setText("✓✓ (read)");
                    case FAILED -> statusLabel.setText("✖");
                }
                statusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #cbd5e1;");

                VBox bubble = new VBox(2, senderLabel, textFlow, timeLabel, new HBox(6, reactionLabel, statusLabel));
                bubble.setPadding(new Insets(8, 12, 8, 12));
                bubble.setMaxWidth(380);

                if (isMine) {
                    bubble.setStyle("-fx-background-color: #4263eb; -fx-background-radius: 12 12 2 12;");
                } else {
                    bubble.setStyle("-fx-background-color: #2c2e33; -fx-background-radius: 12 12 12 2;");
                }

                // ── Row alignment ─────────────────────────────────────────────
                HBox row = new HBox(bubble);
                row.setPadding(new Insets(4, 12, 4, 12));
                row.setAlignment(isMine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

                setGraphic(row);
                setStyle("-fx-background-color: transparent;");
            }
        };
    }
}
