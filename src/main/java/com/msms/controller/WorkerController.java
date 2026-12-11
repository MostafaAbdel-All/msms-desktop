package com.msms.controller;

import com.msms.dao.WorkerDAO;
import com.msms.model.Worker;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class WorkerController {

    @FXML private TextField searchField;
    @FXML private Button btnRefresh;

    @FXML private Label formTitleLabel;
    @FXML private TextField fullNameField;
    @FXML private TextField nationalIdField;
    @FXML private TextField phoneField;
    @FXML private TextField jobTitleField;
    @FXML private TextField dailyWageField;

    @FXML private Button btnSave;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private Button btnClear;
    @FXML private Label statusMessageLabel;

    @FXML private TableView<Worker> workersTable;
    @FXML private TableColumn<Worker, Integer> colId;
    @FXML private TableColumn<Worker, String> colFullName;
    @FXML private TableColumn<Worker, String> colNationalId;
    @FXML private TableColumn<Worker, String> colPhone;
    @FXML private TableColumn<Worker, String> colJobTitle;
    @FXML private TableColumn<Worker, String> colDailyWage;

    private final WorkerDAO workerDAO = new WorkerDAO();
    private final ObservableList<Worker> masterList = FXCollections.observableArrayList();
    private final FilteredList<Worker> filteredList = new FilteredList<>(masterList, p -> true);
    private final NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.US);

    private Worker selectedWorker;

    @FXML
    public void initialize() {
        setupTable();
        setupSearchFilter();
        setupSelectionListener();
        loadWorkers();
    }

    private void setupTable() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()).asObject());
        colFullName.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getFullName())));
        colNationalId.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getNationalId())));
        colPhone.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getPhone())));
        colJobTitle.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getRoleOrSpecialty())));
        colDailyWage.setCellValueFactory(cell -> new SimpleStringProperty(
                numberFormat.format(cell.getValue().getDailyWage()) + " ج.م"
        ));

        workersTable.setItems(filteredList);
    }

    private void setupSearchFilter() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String keyword = newVal == null ? "" : newVal.trim().toLowerCase();
            filteredList.setPredicate(worker -> {
                if (keyword.isEmpty()) {
                    return true;
                }
                String name = nullSafe(worker.getFullName()).toLowerCase();
                String nid = nullSafe(worker.getNationalId()).toLowerCase();
                String phone = nullSafe(worker.getPhone()).toLowerCase();
                String job = nullSafe(worker.getRoleOrSpecialty()).toLowerCase();
                return name.contains(keyword) || nid.contains(keyword) || phone.contains(keyword) || job.contains(keyword);
            });
        });
    }

    private void setupSelectionListener() {
        workersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            } else {
                resetSelectionState();
            }
        });
    }

    private void populateForm(Worker worker) {
        selectedWorker = worker;
        formTitleLabel.setText("تعديل بيانات العامل #" + worker.getId());
        fullNameField.setText(nullSafe(worker.getFullName()));
        nationalIdField.setText(nullSafe(worker.getNationalId()));
        phoneField.setText(nullSafe(worker.getPhone()));
        jobTitleField.setText(nullSafe(worker.getRoleOrSpecialty()));
        dailyWageField.setText(String.valueOf(worker.getDailyWage()));

        btnSave.setDisable(true);
        btnUpdate.setDisable(false);
        btnDelete.setDisable(false);
        setStatus("", false);
    }

    private void resetSelectionState() {
        selectedWorker = null;
        formTitleLabel.setText("إضافة عامل جديد");
        btnSave.setDisable(false);
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
    }

    @FXML
    private void handleRefresh() {
        loadWorkers();
        setStatus("تم تحديث سجل العمال.", false);
    }

    @FXML
    private void handleSave() {
        Worker worker = buildWorkerFromInputs(null);
        if (worker == null) {
            return;
        }

        try {
            if (workerDAO.insert(worker)) {
                loadWorkers();
                handleClear();
                setStatus("تمت إضافة العامل بنجاح.", false);
            } else {
                setStatus("تعذر إضافة العامل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "تعذر حفظ العامل (تأكد من عدم تكرار الرقم القومي): " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedWorker == null) {
            setStatus("يرجى اختيار عامل من الجدول أولاً.", true);
            return;
        }

        Worker updated = buildWorkerFromInputs(selectedWorker);
        if (updated == null) {
            return;
        }

        try {
            if (workerDAO.update(updated)) {
                loadWorkers();
                handleClear();
                setStatus("تم تحديث بيانات العامل بنجاح.", false);
            } else {
                setStatus("لم يتم تحديث أي سجل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "حدث خطأ أثناء تعديل العامل: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedWorker == null) {
            setStatus("يرجى اختيار عامل لحذفه.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد الحذف");
        confirm.setHeaderText(null);
        confirm.setContentText("هل أنت متأكد من حذف العامل: " + nullSafe(selectedWorker.getFullName()) + "؟");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (workerDAO.delete(selectedWorker.getId())) {
                loadWorkers();
                handleClear();
                setStatus("تم حذف العامل.", false);
            } else {
                setStatus("تعذر حذف العامل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "تعذر حذف العامل: " + e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        fullNameField.clear();
        nationalIdField.clear();
        phoneField.clear();
        jobTitleField.clear();
        dailyWageField.clear();
        workersTable.getSelectionModel().clearSelection();
        resetSelectionState();
        setStatus("", false);
    }

    private Worker buildWorkerFromInputs(Worker existing) {
        String fullName = textOrEmpty(fullNameField);
        String nationalId = textOrEmpty(nationalIdField);
        String phone = textOrEmpty(phoneField);
        String jobTitle = textOrEmpty(jobTitleField);
        String wageText = textOrEmpty(dailyWageField);

        if (fullName.isEmpty()) {
            setStatus("الاسم الكامل مطلوب.", true);
            fullNameField.requestFocus();
            return null;
        }

        if (nationalId.isEmpty()) {
            setStatus("الرقم القومي مطلوب.", true);
            nationalIdField.requestFocus();
            return null;
        }

        double wage = 0.0;
        if (!wageText.isEmpty()) {
            try {
                wage = Double.parseDouble(wageText);
                if (wage < 0) {
                    setStatus("اليومية يجب أن تكون رقماً موجباً.", true);
                    dailyWageField.requestFocus();
                    return null;
                }
            } catch (NumberFormatException e) {
                setStatus("يرجى إدخال رقم صحيح أو عشري لليومية.", true);
                dailyWageField.requestFocus();
                return null;
            }
        }

        Worker worker = (existing != null) ? existing : new Worker();
        worker.setFullName(fullName);
        worker.setNationalId(nationalId);
        worker.setPhone(phone);
        worker.setRoleOrSpecialty(jobTitle);
        worker.setDailyWage(wage);
        worker.setActive(true);
        return worker;
    }

    private void loadWorkers() {
        try {
            List<Worker> list = workerDAO.getAll();
            masterList.setAll(list);
        } catch (SQLException e) {
            showError("خطأ في تحميل البيانات", "تعذر قراءة سجل العمال: " + e.getMessage());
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
}