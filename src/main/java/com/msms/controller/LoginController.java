package com.msms.controller;

import com.msms.model.User;
import com.msms.service.AuthService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.util.Callback;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * Controller for the Login View (login.fxml).
 * Team 5 - Integration & QA
 */
public class LoginController {

    private static final String PREF_USERNAME = "remembered_username";
    private static final String PREF_ROLE = "remembered_role";
    private static final String PREF_REMEMBER = "remembered_checked";

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordVisibleField;

    @FXML
    private Button togglePasswordButton;

    @FXML
    private Hyperlink forgotPasswordLink;

    @FXML
    private ComboBox<String> roleComboBox;

    @FXML
    private CheckBox rememberMeCheckBox;

    @FXML
    private Button loginButton;

    @FXML
    private Hyperlink supportLink;

    @FXML
    private Label errorLabel;

    private boolean isPasswordVisible = false;
    private final AuthService authService = AuthService.getInstance();
    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);

    // Map display labels to internal database role codes
    private final Map<String, String> roleMap = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        roleMap.put("مدير النظام (ADMIN)", "ADMIN");
        roleMap.put("محاسب (ACCOUNTANT)", "ACCOUNTANT");
        roleMap.put("مشرف تشغيل (SUPERVISOR)", "SUPERVISOR");

        roleComboBox.setItems(FXCollections.observableArrayList(roleMap.keySet()));

        // Center-align selected value and dropdown items inside roleComboBox
        Callback<ListView<String>, ListCell<String>> centeredCellFactory = lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setAlignment(Pos.CENTER);
                setText(empty || item == null ? null : item);
            }
        };

        roleComboBox.setCellFactory(centeredCellFactory);
        roleComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setAlignment(Pos.CENTER);
                setText(empty || item == null ? null : item);
            }
        });

        // Keep hidden and visible password fields synchronized
        if (passwordVisibleField != null && passwordField != null) {
            passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        }

        // Load saved username, role, and checkbox state if "Remember me" was checked previously
        boolean wasRemembered = prefs.getBoolean(PREF_REMEMBER, false);
        String savedUsername = prefs.get(PREF_USERNAME, "");
        String savedRole = prefs.get(PREF_ROLE, "");

        if (wasRemembered && !savedUsername.isEmpty()) {
            if (rememberMeCheckBox != null) {
                rememberMeCheckBox.setSelected(true);
            }
            usernameField.setText(savedUsername);
            if (!savedRole.isEmpty() && roleMap.containsKey(savedRole)) {
                roleComboBox.setValue(savedRole);
            } else {
                roleComboBox.getSelectionModel().selectFirst();
            }
            passwordField.requestFocus();
        } else {
            if (rememberMeCheckBox != null) {
                rememberMeCheckBox.setSelected(false);
            }
            roleComboBox.getSelectionModel().selectFirst();
        }

        // Allow pressing Enter inside password fields to submit login
        passwordField.setOnAction(this::handleLogin);
        if (passwordVisibleField != null) {
            passwordVisibleField.setOnAction(this::handleLogin);
        }

        // Apply application icon to current Stage
        Platform.runLater(() -> {
            if (usernameField != null && usernameField.getScene() != null
                    && usernameField.getScene().getWindow() instanceof Stage stage) {
                applyAppIcon(stage);
            }
        });
    }

    @FXML
    private void handleTogglePassword(ActionEvent event) {
        if (passwordField == null || passwordVisibleField == null || togglePasswordButton == null) {
            return;
        }

        isPasswordVisible = !isPasswordVisible;

        if (isPasswordVisible) {
            passwordVisibleField.setVisible(true);
            passwordVisibleField.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            togglePasswordButton.setText("🙈");
            passwordVisibleField.requestFocus();
            passwordVisibleField.positionCaret(passwordVisibleField.getText().length());
        } else {
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            passwordVisibleField.setVisible(false);
            passwordVisibleField.setManaged(false);
            togglePasswordButton.setText("👁");
            passwordField.requestFocus();
            passwordField.positionCaret(passwordField.getText().length());
        }
    }

    @FXML
    private void handleForgotPassword(ActionEvent event) {
        if (forgotPasswordLink != null) {
            forgotPasswordLink.setVisited(false);
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("استعادة كلمة المرور / Forgot Password");
        alert.setHeaderText(null);
        alert.setContentText("يرجى التواصل مع مدير النظام (ADMIN) أو الدعم الفني على support@msms.gov.eg لإعادة تعيين كلمة المرور.\nPlease contact the System Administrator or support@msms.gov.eg to reset your password.");
        alert.showAndWait();
    }

    @FXML
    private void handleSupportClick(ActionEvent event) {
        if (supportLink != null) {
            supportLink.setVisited(false);
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("الدعم الفني / Contact Support");
        alert.setHeaderText(null);
        alert.setContentText("البريد الإلكتروني للدعم الفني:\nsupport@msms.gov.eg");
        alert.showAndWait();
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        hideError();

        String username = usernameField.getText() != null ? usernameField.getText().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText() : "";
        String selectedDisplayRole = roleComboBox.getValue();
        String expectedRole = roleMap.get(selectedDisplayRole);

        if (username.isEmpty() || password.isEmpty()) {
            showError("يرجى إدخال اسم المستخدم وكلمة المرور.");
            return;
        }

        boolean authenticated = authService.login(username, password);
        if (!authenticated) {
            showError("اسم المستخدم أو كلمة المرور غير صحيحة، أو الحساب غير نشط.");
            return;
        }

        User loggedInUser = authService.getCurrentUser();
        if (loggedInUser != null && expectedRole != null && !expectedRole.equalsIgnoreCase(loggedInUser.getRole())) {
            authService.logout();
            showError("نوع الحساب المختار لا يتطابق مع صلاحيات هذا المستخدم.");
            return;
        }

        // Save or clear remembered username, role, and checkbox state
        boolean remember = rememberMeCheckBox != null && rememberMeCheckBox.isSelected();
        if (remember) {
            prefs.putBoolean(PREF_REMEMBER, true);
            prefs.put(PREF_USERNAME, username);
            if (selectedDisplayRole != null) {
                prefs.put(PREF_ROLE, selectedDisplayRole);
            }
        } else {
            prefs.putBoolean(PREF_REMEMBER, false);
            prefs.remove(PREF_USERNAME);
            prefs.remove(PREF_ROLE);
        }

        navigateToMainScreen(event);
    }

    private void navigateToMainScreen(ActionEvent event) {
        try {
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            applyAppIcon(stage);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 1280, 800);
            var cssUrl = getClass().getResource("/css/styles.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }

            stage.setScene(scene);
            stage.setTitle("MSMS - نظام إدارة توريد العمالة والمصانع");
            stage.centerOnScreen();
        } catch (IOException | NullPointerException e) {
            System.err.println("[LoginController] Error loading dashboard view: " + e.getMessage());
            showError("تم تسجيل الدخول بنجاح، ولكن تعذر فتح الشاشة الرئيسية (تأكد من وجود dashboard.fxml).");
        }
    }

    private void applyAppIcon(Stage stage) {
        if (stage == null) {
            return;
        }
        try (InputStream is = getClass().getResourceAsStream("/images/msms-logo.png")) {
            if (is != null) {
                stage.getIcons().setAll(new Image(is));
            }
        } catch (Exception ignored) {
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}