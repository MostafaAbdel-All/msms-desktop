package com.msms.app;

import com.msms.service.AuthService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import com.msms.config.DatabaseConnection;

/**
 * Application entry point for MSMS Desktop.
 * Team 5 - Integration & QA
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Initialize Database schema first
            DatabaseConnection.initializeDatabase();

            // Initialize AuthService (ensures default admin exists if users table is empty)
            AuthService.getInstance();

            URL fxmlUrl = getClass().getResource("/fxml/login.fxml");
            if (fxmlUrl == null) {
                throw new IllegalStateException("Could not find /fxml/login.fxml in classpath.");
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1280, 800);

            URL cssUrl = getClass().getResource("/css/styles.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }

            primaryStage.setTitle("MSMS - تسجيل الدخول");
            primaryStage.setMinWidth(1024);
            primaryStage.setMinHeight(700);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("[Main] Failed to start application: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}