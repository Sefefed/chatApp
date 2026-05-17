package com.nexuschat.client.controllers;

import com.nexuschat.client.NetworkClient;
import com.nexuschat.client.models.UserSession;
import com.nexuschat.client.services.NotificationService;
import com.nexuschat.client.services.PacketDispatcher;
import com.nexuschat.shared.constants.NetworkConstants;
import com.nexuschat.shared.enums.PacketType;
import com.nexuschat.shared.packets.AuthPacket;
import com.nexuschat.shared.packets.Packet;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.prefs.Preferences;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

/**
 * Controller for the login / register screen.
 */
public class LoginController {

    private static final Logger LOG = LoggerFactory.getLogger(LoginController.class);

    // ── FXML bindings ─────────────────────────────────────────────────────────
    @FXML
    private BorderPane rootPane;
    // TabPane removed from redesigned UI
    @FXML
    private TextField loginUsername;
    @FXML
    private PasswordField loginPassword;
    @FXML
    private Button loginButton;
    @FXML
    private Label loginStatus;
    private Label registerStatus;

    @FXML
    private TextField loginPasswordVisible;
    @FXML
    private CheckBox showPasswordCheck;
    @FXML
    private CheckBox rememberCheck;

    // Registration handled via dialog in redesigned UI

    // server/port UI removed from login screen — use defaults from NetworkConstants

    // ── Init ──────────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        LOG.info("=== LoginController initializing ===");
        // server fields were removed from the login UI; we will rely on configured defaults

        // Register packet listeners
        PacketDispatcher dispatcher = PacketDispatcher.getInstance();
        LOG.info("Registering packet handlers...");
        dispatcher.register(PacketType.LOGIN_SUCCESS, this::onLoginSuccess);
        dispatcher.register(PacketType.LOGIN_FAILURE, this::onLoginFailure);
        dispatcher.register(PacketType.REGISTER_SUCCESS, this::onRegisterSuccess);
        dispatcher.register(PacketType.REGISTER_FAILURE, this::onRegisterFailure);
        LOG.info("Packet handlers registered successfully");

        // Allow Enter key to submit
        loginPassword.setOnAction(e -> handleLogin());

        // Live validation for login form
        loginUsername.textProperty().addListener((obs, o, n) -> updateLoginButtonState());
        loginPassword.textProperty().addListener((obs, o, n) -> updateLoginButtonState());

        // initialize button states
        updateLoginButtonState();
        updateRegisterButtonState();

        // Preferences: remember username
        Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
        String remembered = prefs.get("login.username", "");
        if (!remembered.isBlank()) {
            loginUsername.setText(remembered);
            rememberCheck.setSelected(true);
        }

        // Show password toggle
        showPasswordCheck.selectedProperty().addListener((obs, oldV, newV) -> {
            if (newV) {
                loginPasswordVisible.setText(loginPassword.getText());
                loginPasswordVisible.setVisible(true);
                loginPasswordVisible.setManaged(true);
                loginPassword.setVisible(false);
                loginPassword.setManaged(false);
            } else {
                loginPassword.setText(loginPasswordVisible.getText());
                loginPassword.setVisible(true);
                loginPassword.setManaged(true);
                loginPasswordVisible.setVisible(false);
                loginPasswordVisible.setManaged(false);
            }
        });

        // Mirror text between the two fields
        loginPassword.textProperty().addListener((obs, o, n) -> {
            if (!showPasswordCheck.isSelected()) loginPasswordVisible.setText(n);
        });
        loginPasswordVisible.textProperty().addListener((obs, o, n) -> {
            if (showPasswordCheck.isSelected()) loginPassword.setText(n);
        });

        fadeIn();
    }

    private void updateLoginButtonState() {
        boolean enable = !loginUsername.getText().trim().isEmpty() && !loginPassword.getText().isEmpty();
        loginButton.setDisable(!enable);
    }

    private void updateRegisterButtonState() {
        // Registration uses modal dialog in the redesigned UI; validation happens there.
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    @FXML
    private void handleLogin() {
        String user = loginUsername.getText().trim();
        String pass = showPasswordCheck.isSelected() ? loginPasswordVisible.getText() : loginPassword.getText();

        LOG.info("=== Login attempt for user: {} ===", user);

        if (user.isEmpty() || pass.isEmpty()) {
            setLoginStatus("Please fill in all fields", true);
            return;
        }

        if (!ensureConnected(false))
            return;

        loginButton.setDisable(true);
        setLoginStatus("Connecting...", false);

        AuthPacket packet = new AuthPacket(PacketType.LOGIN);
        packet.setUsername(user);
        packet.setPassword(pass);

        LOG.info("Sending LOGIN packet for user: {}", user);
        NetworkClient.getInstance().sendPacket(packet);
        LOG.info("LOGIN packet sent, waiting for response...");
    }

    // ── Register ──────────────────────────────────────────────────────────────

    @FXML
    private void handleRegister() {
        // Show a compact registration dialog to collect credentials
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Account");

        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField fldUser = new TextField(); fldUser.setPromptText("Username");
        PasswordField fldPass = new PasswordField(); fldPass.setPromptText("Password");
        PasswordField fldConfirm = new PasswordField(); fldConfirm.setPromptText("Confirm password");

        VBox box = new VBox(8, new Label("Username"), fldUser,
                                new Label("Password"), fldPass,
                                new Label("Confirm"), fldConfirm);
        box.setPrefWidth(320);
        pane.setContent(box);

        // Enable/disable OK button based on simple validation
        Button okBtn = (Button) pane.lookupButton(ButtonType.OK);
        okBtn.setDisable(true);
        fldUser.textProperty().addListener((o,oldV,newV) -> {
            okBtn.setDisable(newV.trim().isEmpty() || fldPass.getText().length() < 6 || !fldPass.getText().equals(fldConfirm.getText()));
        });
        fldPass.textProperty().addListener((o,oldV,newV) -> {
            okBtn.setDisable(fldUser.getText().trim().isEmpty() || newV.length() < 6 || !newV.equals(fldConfirm.getText()));
        });
        fldConfirm.textProperty().addListener((o,oldV,newV) -> {
            okBtn.setDisable(fldUser.getText().trim().isEmpty() || fldPass.getText().length() < 6 || !fldPass.getText().equals(newV));
        });

        dialog.showAndWait().ifPresent(button -> {
            if (button == ButtonType.OK) {
                String user = fldUser.getText().trim();
                String pass = fldPass.getText();
                if (user.isEmpty() || pass.length() < 6) {
                    setRegisterStatus("Invalid input", true);
                    return;
                }
                if (!ensureConnected(true)) return;
                setRegisterStatus("Creating account...", false);
                AuthPacket packet = new AuthPacket(PacketType.REGISTER);
                packet.setUsername(user);
                packet.setPassword(pass);
                NetworkClient.getInstance().sendPacket(packet);
            }
        });
    }

    // ── Packet handlers ───────────────────────────────────────────────────────

    private void onLoginSuccess(Packet raw) {
        LOG.info("=== LOGIN SUCCESS HANDLER CALLED ===");
        try {
            AuthPacket packet = (AuthPacket) raw;
            LOG.info("Login success for user: {}, token: {}", packet.getUsername(), packet.getToken());

            UserSession.getInstance().login(
                packet.getUsername(), packet.getToken(), packet.getAvatarUrl());

            // Remember username if requested
            Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
            if (rememberCheck.isSelected()) prefs.put("login.username", packet.getUsername());
            else prefs.remove("login.username");

            // Unregister login-specific listeners before transitioning
            PacketDispatcher dispatcher = PacketDispatcher.getInstance();
            dispatcher.unregister(PacketType.LOGIN_SUCCESS, this::onLoginSuccess);
            dispatcher.unregister(PacketType.LOGIN_FAILURE, this::onLoginFailure);
            dispatcher.unregister(PacketType.REGISTER_SUCCESS, this::onRegisterSuccess);
            dispatcher.unregister(PacketType.REGISTER_FAILURE, this::onRegisterFailure);

            LOG.info("Opening dashboard for user: {}", packet.getUsername());
            Platform.runLater(this::openMainDashboard);
        } catch (Exception e) {
            LOG.error("Error in onLoginSuccess handler", e);
            setLoginStatus("Login succeeded but failed to open dashboard", true);
        }
    }

    private void onLoginFailure(Packet raw) {
        LOG.info("=== LOGIN FAILURE HANDLER CALLED ===");
        try {
            AuthPacket packet = (AuthPacket) raw;
            LOG.info("Login failed: {}", packet.getMessage());
            loginButton.setDisable(false);
            setLoginStatus(packet.getMessage(), true);
        } catch (Exception e) {
            LOG.error("Error in onLoginFailure handler", e);
            setLoginStatus("Login failed", true);
        }
    }

    private void onRegisterSuccess(Packet raw) {
        LOG.info("=== REGISTER SUCCESS HANDLER CALLED ===");
        try {
            setRegisterStatus("Account created! You can now log in.", false);
            NotificationService.getInstance().showInfo("Account created — please sign in.");
        } catch (Exception e) {
            LOG.error("Error in onRegisterSuccess handler", e);
        }
    }

    private void onRegisterFailure(Packet raw) {
        LOG.info("=== REGISTER FAILURE HANDLER CALLED ===");
        try {
            AuthPacket packet = (AuthPacket) raw;
            LOG.info("Registration failed: {}", packet.getMessage());
            setRegisterStatus(packet.getMessage(), true);
            NotificationService.getInstance().showError(packet.getMessage());
        } catch (Exception e) {
            LOG.error("Error in onRegisterFailure handler", e);
            setRegisterStatus("Registration failed", true);
        }
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    private void openMainDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/view/dashboard.fxml"));
            Scene scene = new Scene(loader.load(), 1100, 720);
            scene.getStylesheets().add(
                    Objects.requireNonNull(getClass().getResource("/styles/dark-theme.css")).toExternalForm());

            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setTitle("NexusChat — " + UserSession.getInstance().getUsername());
            stage.setScene(scene);
            stage.setResizable(true);
            stage.setMinWidth(800);
            stage.setMinHeight(600);

            NotificationService.getInstance().setOwnerStage(stage);
        } catch (IOException e) {
            LOG.error("Failed to load dashboard", e);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean ensureConnected(boolean isRegisterContext) {
        NetworkClient nc = NetworkClient.getInstance();
        if (!nc.isConnected()) {
            String host = NetworkConstants.DEFAULT_HOST;
            int port = NetworkConstants.DEFAULT_PORT;

            if (!nc.connect(host, port)) {
                String msg = "Cannot connect to server at " + host + ":" + port;
                if (isRegisterContext) setRegisterStatus(msg, true);
                else setLoginStatus(msg, true);
                return false;
            }
        }
        return true;
    }

    private void setLoginStatus(String msg, boolean error) {
        loginStatus.setText(msg);
        loginStatus.setStyle(error ? "-fx-text-fill: #ff6b6b;" : "-fx-text-fill: #69db7c;");
        // button state is managed by validation; do not force-enable here
        updateLoginButtonState();
    }

    private void setRegisterStatus(String msg, boolean error) {
        if (registerStatus != null) {
            registerStatus.setText(msg);
            registerStatus.setStyle(error ? "-fx-text-fill: #ff6b6b;" : "-fx-text-fill: #69db7c;");
        } else {
            if (error) NotificationService.getInstance().showError(msg);
            else NotificationService.getInstance().showInfo(msg);
        }
    }

    private void fadeIn() {
        rootPane.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(600), rootPane);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    @FXML
    private void handleGuest() {
        String guest = "guest" + (int)(Math.random() * 9000 + 1000);
        UserSession.getInstance().login(guest, "", null);
        NotificationService.getInstance().showInfo("Continuing as " + guest);
        openMainDashboard();
    }
}
