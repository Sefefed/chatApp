package com.nexuschat.client.services;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Shows brief toast-style notifications inside the application window.
 */
public class NotificationService {

    private static NotificationService instance;

    public static synchronized NotificationService getInstance() {
        if (instance == null) instance = new NotificationService();
        return instance;
    }

    private Stage ownerStage;

    private NotificationService() {}

    public void setOwnerStage(Stage stage) {
        this.ownerStage = stage;
    }

    /**
     * Show a toast notification for {@code durationMs} milliseconds.
     * Safe to call from any thread.
     */
    public void showToast(String message, long durationMs) {
        Platform.runLater(() -> {
            if (ownerStage == null) return;

            Label label = new Label(message);
            label.getStyleClass().add("toast-label");
            label.setStyle("-fx-background-color: #323232; -fx-text-fill: white; " +
                           "-fx-padding: 10 20; -fx-background-radius: 6;");

            StackPane pane = new StackPane(label);
            pane.setAlignment(Pos.CENTER);

            Popup popup = new Popup();
            popup.getContent().add(pane);
            popup.setAutoHide(true);

            double x = ownerStage.getX() + ownerStage.getWidth()  / 2 - 100;
            double y = ownerStage.getY() + ownerStage.getHeight() - 80;
            popup.show(ownerStage, x, y);

            FadeTransition fade = new FadeTransition(Duration.millis(durationMs), pane);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setDelay(Duration.millis(durationMs * 0.7));
            fade.setOnFinished(e -> popup.hide());
            fade.play();
        });
    }

    public void showInfo(String message)    { showToast(message, 2500); }
    public void showError(String message)   { showToast("⚠ " + message, 3500); }
    public void showMention(String message) { showToast("🔔 " + message, 4000); }
}
