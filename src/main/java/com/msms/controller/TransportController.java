package com.msms.controller;

import com.msms.dao.TransportRouteDAO;
import com.msms.model.TransportRoute;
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
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class TransportController {

    @FXML private TextField searchField;
    @FXML private Button btnRefresh;

    @FXML private Label formTitleLabel;
    @FXML private TextField routeNameField;
    @FXML private TextField driverNameField;
    @FXML private TextField phoneField;
    @FXML private TextField costField;
    @FXML private TextField passengerCountField;
    @FXML private Label perPassengerCostLabel;

    @FXML private Button btnSave;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private Button btnClear;
    @FXML private Label statusMessageLabel;

    @FXML private TableView<TransportRoute> routesTable;
    @FXML private TableColumn<TransportRoute, Integer> colId;
    @FXML private TableColumn<TransportRoute, String> colRouteName;
    @FXML private TableColumn<TransportRoute, String> colDriverName;
    @FXML private TableColumn<TransportRoute, String> colPhone;
    @FXML private TableColumn<TransportRoute, String> colCost;
    @FXML private TableColumn<TransportRoute, Integer> colPassengers;
    @FXML private TableColumn<TransportRoute, String> colPerPassenger;

    private final TransportRouteDAO routeDAO = new TransportRouteDAO();
    private final ObservableList<TransportRoute> masterList = FXCollections.observableArrayList();
    private final FilteredList<TransportRoute> filteredList = new FilteredList<>(masterList, p -> true);
    private final NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.US);
    private final DecimalFormat perPassengerFormat = new DecimalFormat("#,##0.##");

    private TransportRoute selectedRoute;

    @FXML
    public void initialize() {
        setupTable();
        setupSearchFilter();
        setupSelectionListener();
        setupLivePerPassengerPreview();
        loadRoutes();
    }

    private void setupTable() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()).asObject());
        colRouteName.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getRouteName())));
        colDriverName.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getDriverName())));
        colPhone.setCellValueFactory(cell -> new SimpleStringProperty(nullSafe(cell.getValue().getPickupPoint())));
        colCost.setCellValueFactory(cell -> new SimpleStringProperty(
                numberFormat.format(cell.getValue().getDailyCost()) + " ج.م"
        ));
        if (colPassengers != null) {
            colPassengers.setCellValueFactory(cell ->
                    new SimpleIntegerProperty(Math.max(0, cell.getValue().getPassengerCount())).asObject()
            );
        }
        if (colPerPassenger != null) {
            colPerPassenger.setCellValueFactory(cell -> new SimpleStringProperty(
                    perPassengerFormat.format(cell.getValue().getCostPerPassenger()) + " ج.م"
            ));
        }

        routesTable.setItems(filteredList);
    }

    private void setupLivePerPassengerPreview() {
        if (costField != null) {
            costField.textProperty().addListener((obs, oldVal, newVal) -> updatePerPassengerPreview());
        }
        if (passengerCountField != null) {
            passengerCountField.textProperty().addListener((obs, oldVal, newVal) -> updatePerPassengerPreview());
        }
        updatePerPassengerPreview();
    }

    private void updatePerPassengerPreview() {
        if (perPassengerCostLabel == null) {
            return;
        }
        double cost = 0.0;
        int passengers = 0;

        if (costField != null && costField.getText() != null && !costField.getText().trim().isEmpty()) {
            try {
                cost = Math.max(0.0, Double.parseDouble(costField.getText().trim()));
            } catch (NumberFormatException ignored) {
                cost = 0.0;
            }
        }
        if (passengerCountField != null && passengerCountField.getText() != null && !passengerCountField.getText().trim().isEmpty()) {
            try {
                passengers = Math.max(0, Integer.parseInt(passengerCountField.getText().trim()));
            } catch (NumberFormatException ignored) {
                passengers = 0;
            }
        }

        double perPassenger = passengers > 0 ? cost / passengers : 0.0;
        perPassengerCostLabel.setText(perPassengerFormat.format(perPassenger) + " ج.م / فرد");
    }

    private void setupSearchFilter() {
        if (searchField == null) {
            return;
        }
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String keyword = normalizeArabic(newVal);
            filteredList.setPredicate(route -> {
                if (keyword.isEmpty()) {
                    return true;
                }
                String name = normalizeArabic(route.getRouteName());
                String driver = normalizeArabic(route.getDriverName());
                String phone = normalizeArabic(route.getPickupPoint());
                String idStr = String.valueOf(route.getId());
                return name.contains(keyword)
                        || driver.contains(keyword)
                        || phone.contains(keyword)
                        || idStr.contains(keyword);
            });
            updateCostSummaryInStatus(null);
        });
    }

    private void setupSelectionListener() {
        routesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            } else {
                resetSelectionState();
            }
        });
    }

    private void populateForm(TransportRoute route) {
        selectedRoute = route;
        formTitleLabel.setText("تعديل خط النقل #" + route.getId());
        routeNameField.setText(nullSafe(route.getRouteName()));
        driverNameField.setText(nullSafe(route.getDriverName()));
        phoneField.setText(nullSafe(route.getPickupPoint()));
        costField.setText(String.valueOf(route.getDailyCost()));
        if (passengerCountField != null) {
            passengerCountField.setText(String.valueOf(Math.max(1, route.getPassengerCount())));
        }
        updatePerPassengerPreview();

        btnSave.setDisable(true);
        btnUpdate.setDisable(false);
        btnDelete.setDisable(false);
        setStatus("", false);
    }

    private void resetSelectionState() {
        selectedRoute = null;
        formTitleLabel.setText("إضافة خط نقل جديد");
        btnSave.setDisable(false);
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
    }

    @FXML
    private void handleRefresh() {
        loadRoutes();
        updateCostSummaryInStatus("تم تحديث قائمة خطوط النقل");
    }

    @FXML
    private void handleSave() {
        TransportRoute route = buildRouteFromInputs(null);
        if (route == null) {
            return;
        }

        try {
            if (routeDAO.insert(route)) {
                loadRoutes();
                handleClear();
                updateCostSummaryInStatus("تمت إضافة خط النقل بنجاح");
            } else {
                setStatus("تعذر إضافة خط النقل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "حدث خطأ أثناء حفظ خط النقل: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedRoute == null) {
            setStatus("يرجى اختيار خط نقل من الجدول أولاً.", true);
            return;
        }

        TransportRoute updated = buildRouteFromInputs(selectedRoute);
        if (updated == null) {
            return;
        }

        try {
            if (routeDAO.update(updated)) {
                loadRoutes();
                handleClear();
                updateCostSummaryInStatus("تم تحديث بيانات خط النقل بنجاح");
            } else {
                setStatus("لم يتم تحديث أي سجل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "حدث خطأ أثناء تعديل خط النقل: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedRoute == null) {
            setStatus("يرجى اختيار خط نقل لحذفه.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد الحذف");
        confirm.setHeaderText(null);
        confirm.setContentText("هل أنت متأكد من حذف خط النقل: " + nullSafe(selectedRoute.getRouteName()) + "؟");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (routeDAO.delete(selectedRoute.getId())) {
                loadRoutes();
                handleClear();
                updateCostSummaryInStatus("تم حذف خط النقل");
            } else {
                setStatus("تعذر حذف خط النقل.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", "تعذر حذف خط النقل: " + e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        routeNameField.clear();
        driverNameField.clear();
        phoneField.clear();
        costField.clear();
        if (passengerCountField != null) {
            passengerCountField.clear();
        }
        updatePerPassengerPreview();
        routesTable.getSelectionModel().clearSelection();
        resetSelectionState();
        updateCostSummaryInStatus(null);
    }

    private TransportRoute buildRouteFromInputs(TransportRoute existing) {
        String routeName = textOrEmpty(routeNameField);
        String driverName = textOrEmpty(driverNameField);
        String phone = textOrEmpty(phoneField);
        String costText = textOrEmpty(costField);
        String passengersText = passengerCountField != null ? textOrEmpty(passengerCountField) : "";

        if (routeName.isEmpty()) {
            setStatus("اسم خط النقل مطلوب.", true);
            routeNameField.requestFocus();
            return null;
        }

        double cost = 0.0;
        if (!costText.isEmpty()) {
            try {
                cost = Double.parseDouble(costText);
                if (cost < 0) {
                    setStatus("تكلفة الرحلة يجب أن تكون رقماً موجباً.", true);
                    costField.requestFocus();
                    return null;
                }
            } catch (NumberFormatException e) {
                setStatus("يرجى إدخال رقم صحيح أو عشري لتكلفة الرحلة.", true);
                costField.requestFocus();
                return null;
            }
        }

        int passengerCount = 1;
        if (!passengersText.isEmpty()) {
            try {
                passengerCount = Integer.parseInt(passengersText);
                if (passengerCount <= 0) {
                    setStatus("عدد الركاب يجب أن يكون أكبر من صفر لحساب تكلفة الفرد.", true);
                    passengerCountField.requestFocus();
                    return null;
                }
            } catch (NumberFormatException e) {
                setStatus("يرجى إدخال رقم صحيح لعدد الركاب.", true);
                passengerCountField.requestFocus();
                return null;
            }
        } else if (cost > 0) {
            setStatus("يرجى إدخال عدد الركاب لحساب تكلفة الفرد.", true);
            if (passengerCountField != null) {
                passengerCountField.requestFocus();
            }
            return null;
        }

        TransportRoute route = (existing != null) ? existing : new TransportRoute();
        route.setRouteName(routeName);
        route.setDriverName(driverName);
        route.setPickupPoint(phone);
        route.setDailyCost(cost);
        route.setPassengerCount(passengerCount);
        route.setActive(true);
        return route;
    }

    private void loadRoutes() {
        try {
            List<TransportRoute> list = routeDAO.getAll();
            masterList.setAll(list);
            updateCostSummaryInStatus(null);
        } catch (SQLException e) {
            showError("خطأ في تحميل البيانات", "تعذر قراءة قائمة خطوط النقل: " + e.getMessage());
        }
    }

    private void updateCostSummaryInStatus(String prefixMessage) {
        double totalCost = 0.0;
        for (TransportRoute route : filteredList) {
            totalCost += Math.max(0.0, route.getDailyCost());
        }
        String summary = "عدد الخطوط: " + filteredList.size()
                + " | إجمالي التكلفة اليومية: " + numberFormat.format(totalCost) + " ج.م";
        if (prefixMessage != null && !prefixMessage.isBlank()) {
            setStatus(prefixMessage + " (" + summary + ")", false);
        } else {
            setStatus(summary, false);
        }
    }

    private String normalizeArabic(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        return input.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\u064B-\\u065F\\u0670]", "")
                .replaceAll("[أإآا]", "ا")
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replaceAll("\\s+", " ");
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