package com.nexuschat.client.controllers;

import com.nexuschat.client.NetworkClient;
import com.nexuschat.client.models.ChatMessage;
import com.nexuschat.client.models.UserSession;
import com.nexuschat.shared.packets.MessagePacket;
import com.nexuschat.shared.enums.PacketType;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.GridPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.List;

public class EmojiPickerController {

  @FXML
  private GridPane grid;
  @FXML
  private VBox root;

  private DashboardController dashboard;

  private final List<String> EMOJIS = List.of(
      "😀", "😁", "😂", "😅", "😊", "😍", "😎", "🤔", "👍", "👎", "🔥", "🎉", "❤️", "😢", "😮");

  public void initialize() {
    int col = 0, row = 0;
    for (String e : EMOJIS) {
      Button b = new Button(e);
      b.getStyleClass().add("icon-button");
      b.setOnMouseClicked((MouseEvent ev) -> onEmojiSelected(e));
      grid.add(b, col, row);
      col++;
      if (col >= 8) {
        col = 0;
        row++;
      }
    }
  }

  public void setDashboard(DashboardController d) {
    this.dashboard = d;
  }

  private void onEmojiSelected(String emoji) {
    if (dashboard == null)
      return;
    ChatMessage sel = dashboard.chatListView.getSelectionModel().getSelectedItem();
    if (sel != null) {
      // react to selected message
      MessagePacket p = new MessagePacket(PacketType.MESSAGE_REACTION);
      p.setMessageId(sel.getMessageId());
      p.setSender(UserSession.getInstance().getUsername());
      p.setRoom(UserSession.getInstance().getCurrentRoom());
      p.setReaction(emoji);
      NetworkClient.getInstance().sendPacket(p);
    } else {
      // insert into message input
      int pos = dashboard.messageInput.getCaretPosition();
      String cur = dashboard.messageInput.getText();
      String updated = cur.substring(0, pos) + emoji + cur.substring(pos);
      dashboard.messageInput.setText(updated);
      dashboard.messageInput.positionCaret(pos + emoji.length());
    }
    close();
  }

  @FXML
  private void close() {
    if (dashboard != null && dashboard.overlayPane != null) {
      dashboard.overlayPane.getChildren().clear();
    }
  }
}
