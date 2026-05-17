package com.nexuschat.client.controllers;

import com.nexuschat.client.NetworkClient;
import com.nexuschat.client.models.UserSession;
import com.nexuschat.shared.packets.FilePacket;
import com.nexuschat.shared.enums.PacketType;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.UUID;

public class FileUploadController {

  @FXML
  private ProgressBar progressBar;
  @FXML
  private Label statusLabel;

  private DashboardController dashboard;

  public void setDashboard(DashboardController d) {
    this.dashboard = d;
  }

  @FXML
  private void chooseFile() {
    FileChooser chooser = new FileChooser();
    File f = chooser.showOpenDialog(null);
    if (f == null)
      return;
    statusLabel.setText("Preparing upload: " + f.getName());

    // Simulate an upload with progress (replace with real chunked upload later)
    new Thread(() -> {
      try {
        for (int i = 1; i <= 100; i++) {
          final int p = i;
          Platform.runLater(() -> progressBar.setProgress(p / 100.0));
          Thread.sleep(12);
        }
        // Send a metadata packet to server
        FilePacket packet = new FilePacket(PacketType.FILE_UPLOAD_COMPLETE);
        packet.setTransferId(UUID.randomUUID().toString());
        packet.setSender(UserSession.getInstance().getUsername());
        packet.setRoom(UserSession.getInstance().getCurrentRoom());
        packet.setFileName(f.getName());
        packet.setFileSize(f.length());
        packet.setMimeType("application/octet-stream");
        NetworkClient.getInstance().sendPacket(packet);

        Platform.runLater(() -> statusLabel.setText("Upload complete: " + f.getName()));
      } catch (InterruptedException e) {
        Platform.runLater(() -> statusLabel.setText("Upload interrupted"));
      }
    }).start();
  }

  @FXML
  private void close() {
    if (dashboard != null && dashboard.overlayPane != null) {
      dashboard.overlayPane.getChildren().clear();
    }
  }
}
