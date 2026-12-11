package com.msms.controller;

import com.msms.dao.FactoryDAO;
import com.msms.model.Factory;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class FactoryController {

    @FXML private TextField searchField;
    @FXML private Button btnRefresh;

    @FXML private Label formTitleLabel;
    @FXML private TextField nameField;
    @FXML private TextField locationField;
    @FXML private TextField phoneField;
    @FXML private TextField rateField;
    @FXML private CheckBox activeCheckBox;

    @FXML private Button btnSave;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private Button btnClear;
    @FXML private Label statusMessageLabel;

    @FXML private TableView<Factory> factoriesTable;
    @FXML private TableColumn<Factory, Integer> colId;
    @FXML private TableColumn<Factory, String> colName;
    @FXML private TableColumn<Factory, String> colLocation;
    @FXML private TableColumn<Factory, String> colPhone;
    @FXML private TableColumn<Factory, String> colRate;
    @FXML private TableColumn<Factory, String> colStatus;

    private final FactoryDAO factoryDAO = new FactoryDAO();
    private final ObservableList<Factory> masterList = FXCollections.observableArrayList();
    private final FilteredList<Factory> filteredList = new FilteredList<>(masterList, p -> true);
    private final NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.US);

    private Factory selectedFactory;

    @FXML
    public void initialize() {
        setupTable();
        setupSearchFilter();
        setupSelectionListener();
        loadFactories();
    }

    private void setupTable() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()).asObject());
        colName.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getName())));
        colLocation.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getLocation())));
        colPhone.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getContactPhone())));
        colRate.setCellValueFactory(cell -> new SimpleStringProperty(
                numberFormat.format(cell.getValue().getDailyBillingRate()) + " ج.م"
        ));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().isActive() ? "نشط" : "متوقف"));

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

        factoriesTable.setItems(filteredList);
    }

    private void setupSearchFilter() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String keyword = newVal == null ? "" : newVal.trim().toLowerCase();
            filteredList.setPredicate(factory -> {
                if (keyword.isEmpty()) {
                    return true;
                }
                String name = nullSafe(factory.getName()).toLowerCase();
                String loc = nullSafe(factory.getLocation()).toLowerCase();
                String phone = nullSafe(factory.getContactPhone()).toLowerCase();
                return name.contains(keyword) || loc.contains(keyword) || phone.contains(keyword);
            });
        });
    }

    private void setupSelectionListener() {
        factoriesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                populateForm(newSelection);
            } else {
                resetSelectionState();
            }
        });
    }

    private void populateForm(Factory factory) {
        selectedFactory = factory;
        formTitleLabel.setText("تعديل بيانات المصنع #" + factory.getId());
        nameField.setText(nullSafe(factory.getName()));
        locationField.setText(nullSafe(factory.getLocation()));
        phoneField.setText(nullSafe(factory.getContactPhone()));
        rateField.setText(String.valueOf(factory.getDailyBillingRate()));
        activeCheckBox.setSelected(factory.isActive());

        btnSave.setDisable(true);
        btnUpdate.setDisable(false);
        btnDelete.setDisable(false);
        setStatus("", false);
    }

    private void resetSelectionState() {
        selectedFactory = null;
        formTitleLabel.setText("إضافة مصنع جديد");
        btnSave.setDisable(false);
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
    }

    @FXML
    private void handleRefresh() {
        loadFactories();
        setStatus("تم تحديث قائمة المصانع.", false);
    }

    @FXML
    private void handleSave() {
        Factory factory = buildFactoryFromInputs(null);
        if (factory == null) {
            return;
        }

        try {
            if (factoryDAO.insert(factory)) {
                loadFactories();
                handleClear();
                setStatus("تمت إضافة المصنع بنجاح.", false);
            } else {
                setStatus("تعذر إضافة المصنع.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "حدث خطأ أثناء حفظ المصنع: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedFactory == null) {
            setStatus("يرجى اختيار مصنع من الجدول أولاً.", true);
            return;
        }

        Factory updated = buildFactoryFromInputs(selectedFactory);
        if (updated == null) {
            return;
        }

        try {
            if (factoryDAO.update(updated)) {
                loadFactories();
                handleClear();
                setStatus("تم تحديث بيانات المصنع بنجاح.", false);
            } else {
                setStatus("لم يتم تحديث أي سجل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "حدث خطأ أثناء تعديل المصنع: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedFactory == null) {
            setStatus("يرجى اختيار مصنع لحذفه.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد الحذف");
        confirm.setHeaderText(null);
        confirm.setContentText("هل أنت متأكد من حذف المصنع: " + nullSafe(selectedFactory.getName()) + "؟");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (factoryDAO.delete(selectedFactory.getId())) {
                loadFactories();
                handleClear();
                setStatus("تم حذف المصنع.", false);
            } else {
                setStatus("تعذر حذف المصنع.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "تعذر حذف المصنع (قد يكون مرتبطاً ببيانات أخرى): " + e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        nameField.clear();
        locationField.clear();
        phoneField.clear();
        rateField.clear();
        activeCheckBox.setSelected(true);
        factoriesTable.getSelectionModel().clearSelection();
        resetSelectionState();
        setStatus("", false);
    }

    private Factory buildFactoryFromInputs(Factory existing) {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String location = locationField.getText() == null ? "" : locationField.getText().trim();
        String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
        String rateText = rateField.getText() == null ? "" : rateField.getText().trim();

        if (name.isEmpty()) {
            setStatus("اسم المصنع مطلوب.", true);
            nameField.requestFocus();
            return null;
        }

        double rate = 0.0;
        if (!rateText.isEmpty()) {
            try {
                rate = Double.parseDouble(rateText);
                if (rate < 0) {
                    setStatus("سعر اليومية يجب أن يكون رقماً موجباً.", true);
                    rateField.requestFocus();
                    return null;
                }
            } catch (NumberFormatException e) {
                setStatus("يرجى إدخال رقم صحيح أو عشري لسعر اليومية.", true);
                rateField.requestFocus();
                return null;
            }
        }

        Factory factory = (existing != null) ? existing : new Factory();
        factory.setName(name);
        factory.setLocation(location);
        factory.setContactPhone(phone);
        factory.setDailyBillingRate(rate);
        factory.setActive(activeCheckBox.isSelected());
        return factory;
    }

    private void loadFactories() {
        try {
            List<Factory> list = factoryDAO.getAll();
            masterList.setAll(list);
        } catch (SQLException e) {
            showError("خطأ في تحميل البيانات", "تعذر قراءة قائمة المصانع: " + e.getMessage());
        }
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
}