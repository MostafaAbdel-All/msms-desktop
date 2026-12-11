package com.msms.controller;

import com.msms.config.DatabaseConnection;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class SecurityController {

    @FXML private Button btnRefresh;

    @FXML private Label formTitleLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField fullNameField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private CheckBox activeCheckBox;

    @FXML private Button btnSave;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private Button btnClear;
    @FXML private Label statusMessageLabel;

    @FXML private TableView<UserRow> usersTable;
    @FXML private TableColumn<UserRow, Integer> colId;
    @FXML private TableColumn<UserRow, String> colUsername;
    @FXML private TableColumn<UserRow, String> colFullName;
    @FXML private TableColumn<UserRow, String> colRole;
    @FXML private TableColumn<UserRow, String> colStatus;

    private final ObservableList<UserRow> usersList = FXCollections.observableArrayList();
    private UserRow selectedUser;

    @FXML
    public void initialize() {
        roleComboBox.setItems(FXCollections.observableArrayList("ADMIN", "SUPERVISOR"));
        roleComboBox.setValue("SUPERVISOR");

        setupTable();
        setupSelectionListener();
        loadUsers();
    }

    private void setupTable() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().id).asObject());
        colUsername.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().username)));
        colFullName.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().fullName)));
        colRole.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().role)));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().active ? "نشط" : "موقوف"));

        colStatus.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(status);
                badge.getStyleClass().removeAll("badge-success", "badge-danger");
                badge.getStyleClass().add("نشط".equals(status) ? "badge-success" : "badge-danger");
                setGraphic(badge);
                setText(null);
            }
        });

        usersTable.setItems(usersList);
    }

    private void setupSelectionListener() {
        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            } else {
                resetSelectionState();
            }
        });
    }

    private void populateForm(UserRow user) {
        selectedUser = user;
        formTitleLabel.setText("تعديل حساب المستخدم #" + user.id);
        usernameField.setText(nullSafe(user.username));
        passwordField.setText(nullSafe(user.password));
        fullNameField.setText(nullSafe(user.fullName));
        roleComboBox.setValue(user.role != null ? user.role : "SUPERVISOR");
        activeCheckBox.setSelected(user.active);

        btnSave.setDisable(true);
        btnUpdate.setDisable(false);
        btnDelete.setDisable(false);
        setStatus("", false);
    }

    private void resetSelectionState() {
        selectedUser = null;
        formTitleLabel.setText("إضافة مستخدم جديد");
        btnSave.setDisable(false);
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
    }

    @FXML
    private void handleRefresh() {
        loadUsers();
        setStatus("تم تحديث قائمة المستخدمين.", false);
    }

    @FXML
    private void handleSave() {
        String username = textOrEmpty(usernameField);
        String password = passwordField.getText() == null ? "" : passwordField.getText().trim();
        String fullName = textOrEmpty(fullNameField);
        String role = roleComboBox.getValue() != null ? roleComboBox.getValue() : "SUPERVISOR";
        int isActive = activeCheckBox.isSelected() ? 1 : 0;

        if (username.isEmpty()) {
            setStatus("اسم المستخدم مطلوب.", true);
            usernameField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            setStatus("كلمة المرور مطلوبة.", true);
            passwordField.requestFocus();
            return;
        }

        String sql = "INSERT INTO users (username, password, full_name, role, is_active) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, fullName.isEmpty() ? username : fullName);
            stmt.setString(4, role);
            stmt.setInt(5, isActive);

            if (stmt.executeUpdate() > 0) {
                loadUsers();
                handleClear();
                setStatus("تمت إضافة المستخدم بنجاح.", false);
            } else {
                setStatus("تعذر إضافة المستخدم.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "تعذر حفظ المستخدم (قد يكون اسم المستخدم مستخدماً مسبقاً): " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedUser == null) {
            setStatus("يرجى اختيار مستخدم من الجدول أولاً.", true);
            return;
        }

        String username = textOrEmpty(usernameField);
        String password = passwordField.getText() == null ? "" : passwordField.getText().trim();
        String fullName = textOrEmpty(fullNameField);
        String role = roleComboBox.getValue() != null ? roleComboBox.getValue() : "SUPERVISOR";
        int isActive = activeCheckBox.isSelected() ? 1 : 0;

        if (username.isEmpty() || password.isEmpty()) {
            setStatus("اسم المستخدم وكلمة المرور مطلوبان.", true);
            return;
        }

        String sql = "UPDATE users SET username = ?, password = ?, full_name = ?, role = ?, is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, fullName.isEmpty() ? username : fullName);
            stmt.setString(4, role);
            stmt.setInt(5, isActive);
            stmt.setInt(6, selectedUser.id);

            if (stmt.executeUpdate() > 0) {
                loadUsers();
                handleClear();
                setStatus("تم تحديث بيانات المستخدم بنجاح.", false);
            } else {
                setStatus("لم يتم تحديث أي سجل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "حدث خطأ أثناء تعديل المستخدم: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedUser == null) {
            setStatus("يرجى اختيار مستخدم لحذفه.", true);
            return;
        }

        if ("admin".equalsIgnoreCase(selectedUser.username)) {
            setStatus("لا يمكن حذف حساب المدير الأساسي (admin).", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد الحذف");
        confirm.setHeaderText(null);
        confirm.setContentText("هل أنت متأكد من حذف الحساب: " + nullSafe(selectedUser.username) + "؟");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, selectedUser.id);
            if (stmt.executeUpdate() > 0) {
                loadUsers();
                handleClear();
                setStatus("تم حذف المستخدم.", false);
            } else {
                setStatus("تعذر حذف المستخدم.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "تعذر حذف المستخدم: " + e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        usernameField.clear();
        passwordField.clear();
        fullNameField.clear();
        roleComboBox.setValue("SUPERVISOR");
        activeCheckBox.setSelected(true);
        usersTable.getSelectionModel().clearSelection();
        resetSelectionState();
        setStatus("", false);
    }

    private void loadUsers() {
        String sql = "SELECT id, username, password, full_name, role, is_active FROM users ORDER BY id ASC";
        ObservableList<UserRow> rows = FXCollections.observableArrayList();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new UserRow(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getString("full_name"),
                        rs.getString("role"),
                        rs.getInt("is_active") == 1
                ));
            }
            usersList.setAll(rows);
        } catch (SQLException e) {
            showError("خطأ في تحميل المستخدمين", e.getMessage());
        }
    }

    private String textOrEmpty(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private void setStatus(String message, boolean isError) {
        statusMessageLabel.setText(message);
        statusMessageLabel.getStyleClass().removeAll("alert-success", "alert-error", "page-subtitle");
        if (message == null || message.isBlank()) {
            statusMessageLabel.getStyleClass().add("page-subtitle");
        } else {
            statusMessageLabel.getStyleClass().add(isError ? "alert-error" : "alert-success");
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private String nullSafe(String value) {
        return value != null ? value : "";
    }

    public static class UserRow {
        private final int id;
        private final String username;
        private final String password;
        private final String fullName;
        private final String role;
        private final boolean active;

        public UserRow(int id, String username, String password, String fullName, String role, boolean active) {
            this.id = id;
            this.username = username;
            this.password = password;
            this.fullName = fullName;
            this.role = role;
            this.active = active;
        }
    }
}