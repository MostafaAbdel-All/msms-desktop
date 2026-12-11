package com.msms.controller;

import com.msms.dao.FactoryDAO;
import com.msms.dao.TransportRouteDAO;
import com.msms.dao.WorkerDAO;
import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.TransportRoute;
import com.msms.model.Worker;
import com.msms.service.AttendanceService;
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
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class AttendanceController {

    private static final String DEFAULT_SHIFT = "الوردية الأولى (صباحية)";

    @FXML private DatePicker filterDatePicker;
    @FXML private Button btnRefresh;

    @FXML private Label formTitleLabel;
    @FXML private ComboBox<Worker> workerComboBox;
    @FXML private ComboBox<Factory> factoryComboBox;
    @FXML private ComboBox<String> shiftComboBox;
    @FXML private DatePicker workDatePicker;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private TextField overtimeField;
    @FXML private ComboBox<TransportRoute> routeComboBox;
    @FXML private CheckBox usedTransportCheckBox;

    // عناصر التسجيل الجماعي
    @FXML private TextField bulkSearchField;
    @FXML private ComboBox<TransportRoute> bulkRouteFilterComboBox;
    @FXML private ListView<Worker> bulkWorkersListView;
    @FXML private Button btnSelectAllWorkers;
    @FXML private Button btnClearWorkerSelection;
    @FXML private Button btnSaveBulk;

    @FXML private Button btnSave;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private Button btnClear;
    @FXML private Label statusMessageLabel;
    @FXML private Label summaryBadgeLabel;

    @FXML private TableView<DailyAttendance> attendanceTable;
    @FXML private TableColumn<DailyAttendance, Integer> colId;
    @FXML private TableColumn<DailyAttendance, String> colWorker;
    @FXML private TableColumn<DailyAttendance, String> colFactory;
    @FXML private TableColumn<DailyAttendance, String> colShift;
    @FXML private TableColumn<DailyAttendance, String> colDate;
    @FXML private TableColumn<DailyAttendance, String> colHours;
    @FXML private TableColumn<DailyAttendance, String> colOvertime;
    @FXML private TableColumn<DailyAttendance, String> colRoute;
    @FXML private TableColumn<DailyAttendance, String> colTransport;
    @FXML private TableColumn<DailyAttendance, String> colStatus;

    private final AttendanceService attendanceService = new AttendanceService();
    private final WorkerDAO workerDAO = new WorkerDAO();
    private final FactoryDAO factoryDAO = new FactoryDAO();
    private final TransportRouteDAO routeDAO = new TransportRouteDAO();

    private final List<Worker> allWorkersCache = new ArrayList<>();
    private final ObservableList<Worker> filteredBulkWorkers = FXCollections.observableArrayList();
    private final Set<Integer> checkedWorkerIds = new HashSet<>();

    private final ObservableList<DailyAttendance> attendanceList = FXCollections.observableArrayList();
    private final Map<Integer, String> workerNamesMap = new HashMap<>();
    private final Map<Integer, Worker> workersByIdMap = new HashMap<>();
    private final Map<Integer, String> factoryNamesMap = new HashMap<>();
    private final Map<Integer, String> routeNamesMap = new HashMap<>();

    private DailyAttendance selectedAttendance;

    @FXML
    public void initialize() {
        LocalDate today = LocalDate.now();
        workDatePicker.setValue(today);
        filterDatePicker.setValue(today);

        shiftComboBox.setItems(FXCollections.observableArrayList(
                "الوردية الأولى (صباحية)",
                "الوردية الثانية (مسائية)",
                "الوردية الثالثة (ليلية)"
        ));
        shiftComboBox.setEditable(true);
        shiftComboBox.setValue(DEFAULT_SHIFT);

        statusComboBox.setItems(FXCollections.observableArrayList("PRESENT", "LATE", "ABSENT"));
        statusComboBox.setValue("PRESENT");

        if (usedTransportCheckBox != null) {
            usedTransportCheckBox.setSelected(true);
        }

        setupConverters();
        setupWorkerRouteAutoSelect();
        setupBulkWorkersList();
        setupTable();
        setupSelectionListener();
        loadLookupLists();
        loadAttendanceForSelectedDate();

        filterDatePicker.valueProperty().addListener((obs, oldDate, newDate) -> loadAttendanceForSelectedDate());
        if (bulkSearchField != null) {
            bulkSearchField.textProperty().addListener((obs, oldText, newText) -> applyBulkWorkerFilters());
        }
        if (bulkRouteFilterComboBox != null) {
            bulkRouteFilterComboBox.valueProperty().addListener((obs, oldR, newR) -> {
                if (newR != null && routeComboBox != null) {
                    selectRouteInComboBox(newR.getId());
                }
                applyBulkWorkerFilters();
            });
        }
    }

    private void setupConverters() {
        workerComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Worker w) {
                if (w == null) return "";
                String name = w.getFullName() != null ? w.getFullName() : ("عامل #" + w.getId());
                return name + " (" + w.getId() + ")";
            }

            @Override
            public Worker fromString(String s) {
                return null;
            }
        });

        factoryComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Factory f) {
                if (f == null) return "";
                return f.getName() != null ? f.getName() : ("مصنع #" + f.getId());
            }

            @Override
            public Factory fromString(String s) {
                return null;
            }
        });

        StringConverter<TransportRoute> routeConverter = new StringConverter<>() {
            @Override
            public String toString(TransportRoute r) {
                if (r == null) return "كل الخطوط";
                String name = r.getRouteName();
                return (name != null && !name.isBlank()) ? name : ("خط #" + r.getId());
            }

            @Override
            public TransportRoute fromString(String s) {
                return null;
            }
        };

        if (routeComboBox != null) {
            routeComboBox.setConverter(routeConverter);
        }
        if (bulkRouteFilterComboBox != null) {
            bulkRouteFilterComboBox.setConverter(routeConverter);
        }
    }

    private void setupWorkerRouteAutoSelect() {
        if (workerComboBox == null || routeComboBox == null) {
            return;
        }
        workerComboBox.valueProperty().addListener((obs, oldW, newW) -> {
            if (newW != null && newW.getTransportRouteId() > 0) {
                selectRouteInComboBox(newW.getTransportRouteId());
            }
        });
    }

    private void selectRouteInComboBox(int routeId) {
        if (routeComboBox == null || routeId <= 0) {
            return;
        }
        for (TransportRoute r : routeComboBox.getItems()) {
            if (r != null && r.getId() == routeId) {
                routeComboBox.setValue(r);
                break;
            }
        }
    }

    private String resolveRouteDisplay(DailyAttendance item) {
        int routeId = item.getTransportRouteId();
        if (routeId <= 0) {
            Worker w = workersByIdMap.get(item.getWorkerId());
            if (w != null) {
                routeId = w.getTransportRouteId();
            }
        }
        if (routeId > 0) {
            return routeNamesMap.getOrDefault(routeId, "خط #" + routeId);
        }
        return "بدون خط";
    }

    private void setupBulkWorkersList() {
        if (bulkWorkersListView == null) {
            return;
        }
        bulkWorkersListView.setItems(filteredBulkWorkers);
        bulkWorkersListView.setCellFactory(lv -> new ListCell<>() {
            private final CheckBox checkBox = new CheckBox();

            {
                checkBox.setOnAction(event -> {
                    Worker item = getItem();
                    if (item != null) {
                        if (checkBox.isSelected()) {
                            checkedWorkerIds.add(item.getId());
                        } else {
                            checkedWorkerIds.remove(item.getId());
                        }
                        setStatus("المحددون للتسجيل الجماعي: " + checkedWorkerIds.size(), false);
                    }
                });
            }

            @Override
            protected void updateItem(Worker item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    String name = (item.getFullName() != null && !item.getFullName().isBlank())
                            ? item.getFullName()
                            : ("عامل #" + item.getId());
                    String routeSuffix = item.getTransportRouteId() > 0
                            ? " — " + routeNamesMap.getOrDefault(item.getTransportRouteId(), "خط #" + item.getTransportRouteId())
                            : "";
                    checkBox.setText(name + " (#" + item.getId() + ")" + routeSuffix);
                    checkBox.setSelected(checkedWorkerIds.contains(item.getId()));
                    setGraphic(checkBox);
                    setText(null);
                }
            }
        });
    }

    private void refreshBulkListSelectionVisuals() {
        if (bulkWorkersListView != null) {
            bulkWorkersListView.setItems(null);
            bulkWorkersListView.setItems(filteredBulkWorkers);
        }
    }

    private void applyBulkWorkerFilters() {
        if (bulkWorkersListView == null) {
            return;
        }
        String query = bulkSearchField != null && bulkSearchField.getText() != null
                ? normalizeArabic(bulkSearchField.getText().trim().toLowerCase(Locale.ROOT))
                : "";
        TransportRoute selectedRoute = bulkRouteFilterComboBox != null ? bulkRouteFilterComboBox.getValue() : null;

        List<Worker> result = allWorkersCache.stream()
                .filter(w -> {
                    if (selectedRoute != null && w.getTransportRouteId() != selectedRoute.getId()) {
                        return false;
                    }
                    if (query.isEmpty()) {
                        return true;
                    }
                    String name = w.getFullName() != null ? normalizeArabic(w.getFullName().toLowerCase(Locale.ROOT)) : "";
                    String idStr = String.valueOf(w.getId());
                    return name.contains(query) || idStr.contains(query);
                })
                .collect(Collectors.toList());

        filteredBulkWorkers.setAll(result);
    }

    private String normalizeArabic(String input) {
        return input
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replace('ؤ', 'و')
                .replace('ئ', 'ي');
    }

    private void setupTable() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()).asObject());
        colWorker.setCellValueFactory(cell -> new SimpleStringProperty(
                workerNamesMap.getOrDefault(cell.getValue().getWorkerId(), "عامل #" + cell.getValue().getWorkerId())
        ));
        colFactory.setCellValueFactory(cell -> new SimpleStringProperty(
                factoryNamesMap.getOrDefault(cell.getValue().getFactoryId(), "مصنع #" + cell.getValue().getFactoryId())
        ));
        if (colShift != null) {
            colShift.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getShiftName() != null && !cell.getValue().getShiftName().isBlank()
                            ? cell.getValue().getShiftName()
                            : DEFAULT_SHIFT
            ));
        }
        colDate.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getAttendanceDate() != null ? cell.getValue().getAttendanceDate().toString() : ""
        ));
        colHours.setCellValueFactory(cell -> {
            DailyAttendance item = cell.getValue();
            boolean absent = "ABSENT".equalsIgnoreCase(item.getStatus());
            double overtime = absent ? 0.0 : Math.max(0.0, item.getOvertimeHours());
            double totalHours = absent ? 0.0 : (8.0 + overtime);
            return new SimpleStringProperty(totalHours + " س");
        });
        colOvertime.setCellValueFactory(cell -> {
            DailyAttendance item = cell.getValue();
            double overtime = "ABSENT".equalsIgnoreCase(item.getStatus()) ? 0.0 : Math.max(0.0, item.getOvertimeHours());
            return new SimpleStringProperty(overtime + " س");
        });
        if (colRoute != null) {
            colRoute.setCellValueFactory(cell -> new SimpleStringProperty(resolveRouteDisplay(cell.getValue())));
        }
        if (colTransport != null) {
            colTransport.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().isUsedTransport() ? "ركب المواصلات" : "على حسابه"
            ));
        }
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStatus() != null ? cell.getValue().getStatus().toUpperCase() : "PRESENT"
        ));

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
                badge.setText(translateStatus(status));
                badge.getStyleClass().removeAll("badge-success", "badge-warning", "badge-danger");
                if ("PRESENT".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("badge-success");
                } else if ("LATE".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("badge-warning");
                } else {
                    badge.getStyleClass().add("badge-danger");
                }
                setGraphic(badge);
                setText(null);
            }
        });

        attendanceTable.setItems(attendanceList);
    }

    private void setupSelectionListener() {
        attendanceTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            } else {
                resetSelectionState();
            }
        });
    }

    private void loadLookupLists() {
        workerNamesMap.clear();
        workersByIdMap.clear();
        factoryNamesMap.clear();
        routeNamesMap.clear();
        allWorkersCache.clear();

        try {
            List<TransportRoute> routes = routeDAO.getAll();
            for (TransportRoute r : routes) {
                routeNamesMap.put(r.getId(), r.getRouteName() != null ? r.getRouteName() : ("خط #" + r.getId()));
            }
            if (routeComboBox != null) {
                routeComboBox.setItems(FXCollections.observableArrayList(routes));
            }
            if (bulkRouteFilterComboBox != null) {
                ObservableList<TransportRoute> routeItems = FXCollections.observableArrayList();
                routeItems.add(null);
                routeItems.addAll(routes);
                bulkRouteFilterComboBox.setItems(routeItems);
                bulkRouteFilterComboBox.setValue(null);
            }
        } catch (SQLException e) {
            showError("خطأ في تحميل خطوط النقل", e.getMessage());
        }

        try {
            List<Worker> workers = workerDAO.getAll();
            allWorkersCache.addAll(workers);
            for (Worker w : workers) {
                workerNamesMap.put(w.getId(), w.getFullName() != null ? w.getFullName() : ("عامل #" + w.getId()));
                workersByIdMap.put(w.getId(), w);
            }
            workerComboBox.setItems(FXCollections.observableArrayList(workers));
            applyBulkWorkerFilters();
        } catch (SQLException e) {
            showError("خطأ في تحميل العمال", e.getMessage());
        }

        try {
            List<Factory> factories = factoryDAO.getAll();
            for (Factory f : factories) {
                factoryNamesMap.put(f.getId(), f.getName() != null ? f.getName() : ("مصنع #" + f.getId()));
            }
            factoryComboBox.setItems(FXCollections.observableArrayList(factories));
        } catch (SQLException e) {
            showError("خطأ في تحميل المصانع", e.getMessage());
        }
    }

    private void loadAttendanceForSelectedDate() {
        LocalDate targetDate = filterDatePicker.getValue() != null ? filterDatePicker.getValue() : LocalDate.now();
        try {
            List<DailyAttendance> list = attendanceService.getAttendanceByDate(targetDate);
            attendanceList.setAll(list);
            int presentCount = attendanceService.countPresentWorkersByDate(targetDate);
            int absentCount = attendanceService.countAbsentWorkersByDate(targetDate);
            int lateCount = attendanceService.countLateWorkersByDate(targetDate);
            double totalOvertime = attendanceService.calculateTotalOvertimeHours(targetDate, targetDate, null);
            summaryBadgeLabel.setText(
                    "حاضرون: " + presentCount +
                    " | متأخرون: " + lateCount +
                    " | غائبون: " + absentCount +
                    " | إضافي: " + totalOvertime + " س" +
                    " (إجمالي: " + list.size() + ")"
            );
        } catch (SQLException e) {
            showError("خطأ في تحميل الحضور", e.getMessage());
        }
    }

    private void populateForm(DailyAttendance record) {
        selectedAttendance = record;
        formTitleLabel.setText("تعديل سجل حضور #" + record.getId());

        for (Worker w : workerComboBox.getItems()) {
            if (w.getId() == record.getWorkerId()) {
                workerComboBox.setValue(w);
                break;
            }
        }

        for (Factory f : factoryComboBox.getItems()) {
            if (f.getId() == record.getFactoryId()) {
                factoryComboBox.setValue(f);
                break;
            }
        }

        int effectiveRouteId = record.getTransportRouteId();
        if (effectiveRouteId <= 0) {
            Worker w = workersByIdMap.get(record.getWorkerId());
            if (w != null) {
                effectiveRouteId = w.getTransportRouteId();
            }
        }
        if (routeComboBox != null) {
            routeComboBox.getSelectionModel().clearSelection();
            if (effectiveRouteId > 0) {
                selectRouteInComboBox(effectiveRouteId);
            }
        }

        String shift = (record.getShiftName() != null && !record.getShiftName().isBlank())
                ? record.getShiftName()
                : DEFAULT_SHIFT;
        shiftComboBox.setValue(shift);

        workDatePicker.setValue(record.getAttendanceDate() != null ? record.getAttendanceDate() : LocalDate.now());
        statusComboBox.setValue(record.getStatus() != null ? record.getStatus().toUpperCase() : "PRESENT");
        overtimeField.setText(String.valueOf(record.getOvertimeHours()));
        if (usedTransportCheckBox != null) {
            usedTransportCheckBox.setSelected(record.isUsedTransport());
        }

        btnSave.setDisable(true);
        btnUpdate.setDisable(false);
        btnDelete.setDisable(false);
        setStatus("", false);
    }

    private void resetSelectionState() {
        selectedAttendance = null;
        formTitleLabel.setText("تسجيل حضور يومي");
        btnSave.setDisable(false);
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
    }

    @FXML
    private void handleRefresh() {
        loadLookupLists();
        loadAttendanceForSelectedDate();
        setStatus("تم تحديث سجل الحضور.", false);
    }

    @FXML
    private void handleSelectAllWorkers() {
        for (Worker w : filteredBulkWorkers) {
            checkedWorkerIds.add(w.getId());
        }
        refreshBulkListSelectionVisuals();
        setStatus("تم تحديد " + checkedWorkerIds.size() + " عامل.", false);
    }

    @FXML
    private void handleClearWorkerSelection() {
        checkedWorkerIds.clear();
        refreshBulkListSelectionVisuals();
        setStatus("تم إلغاء تحديد العمال.", false);
    }

    @FXML
    private void handleSaveBulk() {
        Factory selectedFactory = factoryComboBox.getValue();
        String shiftValue = resolveShiftValue();
        LocalDate date = workDatePicker.getValue();
        String status = statusComboBox.getValue();
        boolean usedTransport = usedTransportCheckBox == null || usedTransportCheckBox.isSelected();
        TransportRoute bulkSelectedRoute = bulkRouteFilterComboBox != null ? bulkRouteFilterComboBox.getValue() : null;
        TransportRoute formSelectedRoute = routeComboBox != null ? routeComboBox.getValue() : null;

        if (selectedFactory == null) {
            setStatus("يرجى اختيار المصنع للتسجيل الجماعي.", true);
            return;
        }
        if (date == null) {
            setStatus("يرجى تحديد تاريخ اليوم.", true);
            return;
        }
        if (status == null || status.isBlank()) {
            setStatus("يرجى تحديد حالة الحضور.", true);
            return;
        }
        if (checkedWorkerIds.isEmpty()) {
            setStatus("يرجى تحديد عامل واحد على الأقل من قائمة التسجيل الجماعي.", true);
            return;
        }

        double overtime = parseOvertimeOrNull();
        if (Double.isNaN(overtime)) {
            return;
        }

        int savedCount = 0;
        try {
            for (Worker w : allWorkersCache) {
                if (!checkedWorkerIds.contains(w.getId())) {
                    continue;
                }
                int routeId = 0;
                if (bulkSelectedRoute != null) {
                    routeId = bulkSelectedRoute.getId();
                } else if (formSelectedRoute != null) {
                    routeId = formSelectedRoute.getId();
                } else if (w.getTransportRouteId() > 0) {
                    routeId = w.getTransportRouteId();
                }

                DailyAttendance record = new DailyAttendance();
                record.setWorkerId(w.getId());
                record.setFactoryId(selectedFactory.getId());
                record.setShiftName(shiftValue);
                record.setAttendanceDate(date);
                record.setStatus(status);
                record.setOvertimeHours("ABSENT".equalsIgnoreCase(status) ? 0.0 : overtime);
                boolean rowUsedTransport = !"ABSENT".equalsIgnoreCase(status) && usedTransport;
                record.setUsedTransport(rowUsedTransport);
                record.setTransportRouteId(rowUsedTransport ? routeId : 0);

                if (attendanceService.recordOrUpdateAttendance(record)) {
                    savedCount++;
                }
            }

            checkedWorkerIds.clear();
            refreshBulkListSelectionVisuals();
            filterDatePicker.setValue(date);
            loadAttendanceForSelectedDate();
            setStatus("تم تسجيل حضور (" + savedCount + ") عامل في (" + selectedFactory.getName() + " - " + shiftValue + ").", false);
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء التسجيل الجماعي", e.getMessage());
        }
    }

    @FXML
    private void handleSave() {
        DailyAttendance record = buildAttendanceFromInputs(null);
        if (record == null) {
            return;
        }

        try {
            if (attendanceService.recordOrUpdateAttendance(record)) {
                filterDatePicker.setValue(record.getAttendanceDate());
                loadAttendanceForSelectedDate();
                handleClear();
                setStatus("تم تسجيل الحضور في (" + record.getShiftName() + ") بنجاح.", false);
            } else {
                setStatus("تعذر تسجيل الحضور.", true);
            }
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء التسجيل", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedAttendance == null) {
            setStatus("يرجى اختيار سجل حضور من الجدول أولاً.", true);
            return;
        }

        DailyAttendance updated = buildAttendanceFromInputs(selectedAttendance);
        if (updated == null) {
            return;
        }

        try {
            if (attendanceService.updateAttendance(updated)) {
                loadAttendanceForSelectedDate();
                handleClear();
                setStatus("تم تحديث سجل الحضور بنجاح.", false);
            } else {
                setStatus("لم يتم تحديث أي سجل.", true);
            }
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء التحديث", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedAttendance == null) {
            setStatus("يرجى اختيار سجل لحذفه.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد الحذف");
        confirm.setHeaderText(null);
        confirm.setContentText("هل أنت متأكد من حذف سجل الحضور رقم #" + selectedAttendance.getId() + "؟");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (attendanceService.deleteAttendance(selectedAttendance.getId())) {
                loadAttendanceForSelectedDate();
                handleClear();
                setStatus("تم حذف سجل الحضور.", false);
            } else {
                setStatus("تعذر حذف سجل الحضور.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        workerComboBox.getSelectionModel().clearSelection();
        factoryComboBox.getSelectionModel().clearSelection();
        if (routeComboBox != null) {
            routeComboBox.getSelectionModel().clearSelection();
        }
        shiftComboBox.setValue(DEFAULT_SHIFT);
        workDatePicker.setValue(filterDatePicker.getValue() != null ? filterDatePicker.getValue() : LocalDate.now());
        statusComboBox.setValue("PRESENT");
        overtimeField.clear();
        if (usedTransportCheckBox != null) {
            usedTransportCheckBox.setSelected(true);
        }
        attendanceTable.getSelectionModel().clearSelection();
        resetSelectionState();
        setStatus("", false);
    }

    private String resolveShiftValue() {
        String shiftValue = shiftComboBox.getValue();
        if (shiftValue == null || shiftValue.isBlank()) {
            shiftValue = shiftComboBox.getEditor() != null ? shiftComboBox.getEditor().getText() : "";
        }
        return (shiftValue == null || shiftValue.isBlank()) ? DEFAULT_SHIFT : shiftValue.trim();
    }

    private double parseOvertimeOrNull() {
        String overtimeText = overtimeField.getText() == null ? "" : overtimeField.getText().trim();
        if (overtimeText.isEmpty()) {
            return 0.0;
        }
        try {
            double overtime = Double.parseDouble(overtimeText);
            if (overtime < 0) {
                setStatus("ساعات الإضافي يجب أن تكون رقماً موجباً.", true);
                overtimeField.requestFocus();
                return Double.NaN;
            }
            return overtime;
        } catch (NumberFormatException e) {
            setStatus("يرجى إدخال رقم صحيح أو عشري لساعات الإضافي.", true);
            overtimeField.requestFocus();
            return Double.NaN;
        }
    }

    private DailyAttendance buildAttendanceFromInputs(DailyAttendance existing) {
        Worker selectedWorker = workerComboBox.getValue();
        Factory selectedFactory = factoryComboBox.getValue();
        String shiftValue = resolveShiftValue();
        LocalDate date = workDatePicker.getValue();
        String status = statusComboBox.getValue();

        if (selectedWorker == null) {
            setStatus("يرجى اختيار العامل.", true);
            return null;
        }
        if (selectedFactory == null) {
            setStatus("يرجى اختيار المصنع.", true);
            return null;
        }
        if (date == null) {
            setStatus("يرجى تحديد تاريخ اليوم.", true);
            return null;
        }
        if (status == null || status.isBlank()) {
            setStatus("يرجى تحديد حالة الحضور.", true);
            return null;
        }

        double overtime = parseOvertimeOrNull();
        if (Double.isNaN(overtime)) {
            return null;
        }

        boolean usedTransport = (usedTransportCheckBox == null || usedTransportCheckBox.isSelected())
                && !"ABSENT".equalsIgnoreCase(status);

        int routeId = 0;
        if (usedTransport) {
            TransportRoute chosenRoute = routeComboBox != null ? routeComboBox.getValue() : null;
            if (chosenRoute != null) {
                routeId = chosenRoute.getId();
            } else if (selectedWorker.getTransportRouteId() > 0) {
                routeId = selectedWorker.getTransportRouteId();
            }
        }

        DailyAttendance record = (existing != null) ? existing : new DailyAttendance();
        record.setWorkerId(selectedWorker.getId());
        record.setFactoryId(selectedFactory.getId());
        record.setShiftName(shiftValue);
        record.setAttendanceDate(date);
        record.setStatus(status);
        record.setOvertimeHours("ABSENT".equalsIgnoreCase(status) ? 0.0 : overtime);
        record.setUsedTransport(usedTransport);
        record.setTransportRouteId(routeId);
        return record;
    }

    private String translateStatus(String status) {
        if ("PRESENT".equalsIgnoreCase(status)) return "حاضر";
        if ("LATE".equalsIgnoreCase(status)) return "متأخر";
        if ("ABSENT".equalsIgnoreCase(status)) return "غائب";
        return status;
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
}