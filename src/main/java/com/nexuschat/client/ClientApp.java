package com.nexuschat.client;

import com.nexuschat.client.controllers.LoginController;
import com.nexuschat.shared.constants.AppConstants;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

/**
 * JavaFX entry point for the NexusChat client.
 */
public class ClientApp extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(ClientApp.class);

    @Override
    public void start(Stage primaryStage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/view/login.fxml"));
        Scene scene = new Scene(loader.load(), 720, 780);
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/styles/dark-theme.css")).toExternalForm());
        // login-specific stylesheet is referenced directly in login.fxml

        primaryStage.setTitle(AppConstants.APP_NAME + " — Sign In");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();

        LOG.info("NexusChat client started");
    }

    @Override
    public void stop() {
        // Cleanly disconnect if the window is closed
        NetworkClient client = NetworkClient.getInstance();
        if (client.isConnected()) {
            client.disconnect();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
