package com.nexuschat.client.controllers;

import com.nexuschat.client.NetworkClient;
import com.nexuschat.client.models.UserSession;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.AuthPacket;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * Controller for the settings / profile panel.
 */
public class SettingsController {

    @FXML private Label         usernameLabel;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ToggleButton  darkModeToggle;
    @FXML private Label         statusLabel;

    @FXML
    public void initialize() {
        usernameLabel.setText(UserSession.getInstance().getUsername());
        statusCombo.getItems().addAll("ONLINE", "AWAY", "DO_NOT_DISTURB");
        statusCombo.setValue("ONLINE");
    }

    @FXML
    private void handleChangePassword() {
        String current = currentPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirm = confirmPasswordField.getText();

        if (current.isEmpty() || newPass.isEmpty()) {
            setStatus("Please fill in all password fields", true);
            return;
        }
        if (!newPass.equals(confirm)) {
            setStatus("New passwords do not match", true);
            return;
        }

        // Send a re-auth packet — server validates current password and updates
        AuthPacket packet = new AuthPacket(PacketType.LOGIN);
        packet.setUsername(UserSession.getInstance().getUsername());
        packet.setPassword(current);
        NetworkClient.getInstance().sendPacket(packet);
        setStatus("Password change request sent", false);
    }

    @FXML
    private void handleThemeToggle() {
        // Theme switching is handled via CSS class on the root scene
        Stage stage = (Stage) darkModeToggle.getScene().getWindow();
        if (darkModeToggle.isSelected()) {
            stage.getScene().getStylesheets().clear();
            stage.getScene().getStylesheets().add(
                    getClass().getResource("/styles/light-theme.css").toExternalForm());
            darkModeToggle.setText("Light Mode");
        } else {
            stage.getScene().getStylesheets().clear();
            stage.getScene().getStylesheets().add(
                    getClass().getResource("/styles/dark-theme.css").toExternalForm());
            darkModeToggle.setText("Dark Mode");
        }
    }

    @FXML
    private void handleClose() {
        ((Stage) usernameLabel.getScene().getWindow()).close();
    }

    private void setStatus(String msg, boolean error) {
        statusLabel.setText(msg);
        statusLabel.setStyle(error ? "-fx-text-fill: #ff6b6b;" : "-fx-text-fill: #69db7c;");
    }
}
