package com.msms.controller;

import com.msms.dao.AdvanceAndPayrollDAO;
import com.msms.dao.DailyAttendanceDAO;
import com.msms.dao.FactoryDAO;
import com.msms.dao.WorkerDAO;
import com.msms.model.AdvanceAndPayroll;
import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.Worker;
import com.msms.service.PayrollService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.AttributedString;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.zip.Deflater;

public class PayrollController {

    private static final double RENDER_SCALE = 2.5;
    private static final String DEFAULT_SHIFT = "الوردية الأولى (صباحية)";

    @FXML private Button btnRefresh;

    @FXML private ComboBox<Worker> workerComboBox;
    @FXML private TextField advanceAmountField;
    @FXML private DatePicker entryDatePicker;
    @FXML private Label netPayResultLabel;
    @FXML private Label workerDetailsSummaryLabel;

    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;

    @FXML private Button btnSaveAdvance;
    @FXML private Button btnCalculatePay;
    @FXML private Button btnSettlePay;
    @FXML private Button btnPrintPayslip;
    @FXML private Button btnDeleteEntry;
    @FXML private Button btnClear;
    @FXML private Label statusMessageLabel;
    @FXML private Label totalAdvancesBadgeLabel;

    @FXML private TableView<AdvanceAndPayroll> payrollTable;
    @FXML private TableColumn<AdvanceAndPayroll, Integer> colId;
    @FXML private TableColumn<AdvanceAndPayroll, String> colWorker;
    @FXML private TableColumn<AdvanceAndPayroll, String> colAdvanceAmount;
    @FXML private TableColumn<AdvanceAndPayroll, String> colDate;

    private final PayrollService payrollService = new PayrollService();
    private final AdvanceAndPayrollDAO payrollDAO = new AdvanceAndPayrollDAO();
    private final WorkerDAO workerDAO = new WorkerDAO();
    private final FactoryDAO factoryDAO = new FactoryDAO();
    private final DailyAttendanceDAO attendanceDAO = new DailyAttendanceDAO();

    private final ObservableList<AdvanceAndPayroll> entriesList = FXCollections.observableArrayList();
    private final Map<Integer, String> workerNamesMap = new HashMap<>();
    private final NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.US);

    private AdvanceAndPayroll selectedEntry;

    @FXML
    public void initialize() {
        LocalDate today = LocalDate.now();
        entryDatePicker.setValue(today);
        startDatePicker.setValue(today.withDayOfMonth(1));
        endDatePicker.setValue(today);

        preventButtonTextTruncation();
        setupWorkerConverter();
        setupTable();
        setupSelectionListener();
        loadWorkers();
        loadPayrollEntries();

        workerComboBox.valueProperty().addListener((obs, oldW, newW) -> {
            if (newW != null) {
                handleCalculatePay();
            } else if (workerDetailsSummaryLabel != null) {
                workerDetailsSummaryLabel.setText("اختر عاملاً لعرض المصانع التي نزلها والورديات والأيام والسُلف");
            }
        });
        startDatePicker.valueProperty().addListener((obs, o, n) -> {
            if (workerComboBox.getValue() != null) {
                handleCalculatePay();
            }
        });
        endDatePicker.valueProperty().addListener((obs, o, n) -> {
            if (workerComboBox.getValue() != null) {
                handleCalculatePay();
            }
        });
    }

    private void preventButtonTextTruncation() {
        Button[] buttons = {
                btnRefresh, btnSaveAdvance, btnCalculatePay,
                btnSettlePay, btnPrintPayslip, btnDeleteEntry, btnClear
        };
        for (Button b : buttons) {
            if (b != null) {
                b.setMinWidth(Region.USE_PREF_SIZE);
            }
        }
    }

    private void setupWorkerConverter() {
        workerComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Worker w) {
                if (w == null) return "";
                String name = w.getFullName() != null ? w.getFullName() : ("عامل #" + w.getId());
                return name + " (" + numberFormat.format(w.getDailyWage()) + " ج.م/يوم)";
            }

            @Override
            public Worker fromString(String s) {
                return null;
            }
        });
    }

    private void setupTable() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()).asObject());
        colWorker.setCellValueFactory(cell -> new SimpleStringProperty(
                workerNamesMap.getOrDefault(cell.getValue().getWorkerId(), "عامل #" + cell.getValue().getWorkerId())
        ));
        colAdvanceAmount.setCellValueFactory(cell -> {
            AdvanceAndPayroll item = cell.getValue();
            if ("PAYROLL".equalsIgnoreCase(item.getEntryType())) {
                String info = item.getNotes() != null ? item.getNotes() : "مرتب مصروف";
                return new SimpleStringProperty(numberFormat.format(Math.round(item.getAmount())) + " ج.م | " + info);
            }
            return new SimpleStringProperty(numberFormat.format(Math.round(item.getAmount())) + " ج.م (سلفة)");
        });
        colDate.setCellValueFactory(cell -> {
            AdvanceAndPayroll item = cell.getValue();
            String dateStr = item.getEntryDate() != null ? item.getEntryDate().toString() : "";
            if ("PAYROLL".equalsIgnoreCase(item.getEntryType()) && item.getPeriodLabel() != null) {
                return new SimpleStringProperty(dateStr + " | " + item.getPeriodLabel());
            }
            return new SimpleStringProperty(dateStr);
        });

        payrollTable.setItems(entriesList);
    }

    private void setupSelectionListener() {
        payrollTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            selectedEntry = newVal;
            boolean isAdvanceRow = newVal != null && !"PAYROLL".equalsIgnoreCase(newVal.getEntryType());
            btnDeleteEntry.setDisable(!isAdvanceRow);
            if (newVal != null) {
                for (Worker w : workerComboBox.getItems()) {
                    if (w.getId() == newVal.getWorkerId()) {
                        workerComboBox.setValue(w);
                        break;
                    }
                }
                if (isAdvanceRow) {
                    advanceAmountField.setText(String.valueOf(newVal.getAmount()));
                }
                if (newVal.getEntryDate() != null) {
                    entryDatePicker.setValue(newVal.getEntryDate());
                }
            }
        });
    }

    private void loadWorkers() {
        workerNamesMap.clear();
        try {
            List<Worker> workers = workerDAO.getAll();
            for (Worker w : workers) {
                workerNamesMap.put(w.getId(), w.getFullName() != null ? w.getFullName() : ("عامل #" + w.getId()));
            }
            workerComboBox.setItems(FXCollections.observableArrayList(workers));
        } catch (SQLException e) {
            showError("خطأ في تحميل العمال", e.getMessage());
        }
    }

    private void loadPayrollEntries() {
        try {
            List<AdvanceAndPayroll> allAdvances = payrollDAO.getAll();
            List<AdvanceAndPayroll> displayRows = new ArrayList<>();

            double openSum = 0.0;
            for (AdvanceAndPayroll item : allAdvances) {
                if ("ADVANCE".equalsIgnoreCase(item.getEntryType()) && !item.isSettled()) {
                    openSum += item.getAmount();
                    displayRows.add(item);
                }
            }

            List<PayrollService.SettledPeriodRecord> settlements = payrollService.getAllSettledPeriods();
            for (PayrollService.SettledPeriodRecord s : settlements) {
                AdvanceAndPayroll paidRow = new AdvanceAndPayroll();
                paidRow.setId(s.id);
                paidRow.setWorkerId(s.workerId);
                paidRow.setEntryType("PAYROLL");
                paidRow.setAmount(s.netPaid);
                paidRow.setEntryDate(s.settledDate);
                paidRow.setPeriodLabel("من " + s.startDate + " إلى " + s.endDate);
                paidRow.setNotes("مصروف (" + s.settledShiftsCount + " وردية)");
                paidRow.setSettled(true);
                displayRows.add(paidRow);
            }

            entriesList.setAll(displayRows);
            totalAdvancesBadgeLabel.setText("إجمالي السُلف المفتوحة: " + numberFormat.format(Math.round(openSum)) + " ج.م");
        } catch (SQLException e) {
            showError("خطأ في تحميل السجل", e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        loadWorkers();
        loadPayrollEntries();
        setStatus("تم تحديث السجل.", false);
    }

    @FXML
    private void handleSaveAdvance() {
        Worker worker = workerComboBox.getValue();
        if (worker == null) {
            setStatus("يرجى اختيار العامل أولاً.", true);
            return;
        }

        String amountText = advanceAmountField.getText() == null ? "" : advanceAmountField.getText().trim();
        if (amountText.isEmpty()) {
            setStatus("يرجى إدخال قيمة السلفة.", true);
            advanceAmountField.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                setStatus("قيمة السلفة يجب أن تكون أكبر من صفر.", true);
                advanceAmountField.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            setStatus("يرجى إدخال رقم صحيح أو عشري لقيمة السلفة.", true);
            advanceAmountField.requestFocus();
            return;
        }

        LocalDate date = entryDatePicker.getValue() != null ? entryDatePicker.getValue() : LocalDate.now();

        AdvanceAndPayroll entry = new AdvanceAndPayroll();
        entry.setWorkerId(worker.getId());
        entry.setEntryType("ADVANCE");
        entry.setAmount(amount);
        entry.setEntryDate(date);
        entry.setSettled(false);

        try {
            if (payrollService.addEntry(entry)) {
                loadPayrollEntries();
                handleClear();
                setStatus("تم تسجيل السلفة بنجاح.", false);
            } else {
                setStatus("تعذر تسجيل السلفة.", true);
            }
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء حفظ السلفة", e.getMessage());
        }
    }

    @FXML
    private void handleCalculatePay() {
        Worker worker = workerComboBox.getValue();
        if (worker == null) {
            setStatus("يرجى اختيار العامل لحساب صافي المستحق.", true);
            return;
        }

        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start == null || end == null) {
            setStatus("يرجى تحديد تاريخ البداية والنهاية.", true);
            return;
        }
        if (end.isBefore(start)) {
            setStatus("تاريخ النهاية يجب أن يكون بعد أو مساوياً لتاريخ البداية.", true);
            return;
        }

        try {
            WorkerPayslipData slip = buildWorkerPayslipData(worker, start, end);
            netPayResultLabel.setText(numberFormat.format(Math.round(slip.netPay)) + " ج.م");

            String factoriesDetail = slip.factoryRows.isEmpty()
                    ? "لا توجد ورديات مسجلة"
                    : slip.factoryRows.stream()
                            .map(r -> r.factoryName + ": " + r.shiftsCount + " وردية ("
                                    + String.join("، ", r.shiftLabels) + ")")
                            .collect(Collectors.joining(" | "));

            String advancesDetail = slip.advanceRows.isEmpty()
                    ? "لا توجد سُلف مفتوحة"
                    : slip.advanceRows.stream()
                            .map(a -> a.date + " (" + numberFormat.format(a.amount) + " ج.م)")
                            .collect(Collectors.joining("، "));

            String remainingNote = slip.remainingAdvance > 0
                    ? "\nسلفة متبقية مُرحّلة للفترة القادمة: " + numberFormat.format(Math.round(slip.remainingAdvance)) + " ج.م"
                    : "";

            if (workerDetailsSummaryLabel != null) {
                workerDetailsSummaryLabel.setText(
                        "المصانع: " + factoriesDetail + "\nالسُلف المفتوحة: " + advancesDetail + remainingNote
                );
            }

            if (slip.alreadySettledForPeriod) {
                setStatus("تم تصفية وصرف مرتب هذه الفترة مسبقاً | الأيام المصروفة: " + slip.settledShiftsCount, false);
            } else {
                setStatus("الأيام غير المصروفة: " + slip.unsettledShiftsCount
                        + " | الأيام المصروفة: " + slip.settledShiftsCount
                        + " | الإضافي: " + slip.totalOvertimeHours + " س"
                        + " | السلف المفتوحة: " + numberFormat.format(Math.round(slip.totalAdvances)) + " ج.م"
                        + (slip.remainingAdvance > 0 ? " | متبقي سلفة: " + numberFormat.format(Math.round(slip.remainingAdvance)) + " ج.م" : ""),
                        false);
            }
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء حساب المرتب", e.getMessage());
        }
    }

    @FXML
    private void handleSettlePay() {
        Worker worker = workerComboBox.getValue();
        if (worker == null) {
            setStatus("يرجى اختيار العامل أولاً لاعتماد وصرف المرتب.", true);
            return;
        }

        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start == null || end == null || end.isBefore(start)) {
            setStatus("يرجى تحديد فترة زمنية صحيحة.", true);
            return;
        }

        try {
            PayrollService.PayrollBreakdown preview = payrollService.calculateBreakdown(worker.getId(), start, end);
            if (preview.alreadySettledForPeriod || preview.unsettledShiftsCount == 0) {
                netPayResultLabel.setText("0 ج.م");
                setStatus("تم تصفية وصرف مرتب هذه الفترة مسبقاً.", true);
                return;
            }

            String wName = worker.getFullName() != null ? worker.getFullName() : ("عامل #" + worker.getId());

            String confirmMsg = "اعتماد وصرف مرتب العامل: " + wName
                    + "\nالفترة: من " + start + " إلى " + end
                    + "\nالورديات غير المصروفة: " + preview.unsettledShiftsCount + " وردية"
                    + "\nإجمالي الاستحقاق: " + numberFormat.format(Math.round(preview.grossPay)) + " ج.م"
                    + "\nإجمالي السُلف المفتوحة: " + numberFormat.format(Math.round(preview.openAdvances)) + " ج.م"
                    + "\nصافي المستحق للصرف: " + numberFormat.format(Math.round(preview.netPay)) + " ج.م"
                    + (preview.remainingAdvance > 0
                            ? "\nسلفة متبقية ستُرحّل للفترة القادمة: " + numberFormat.format(Math.round(preview.remainingAdvance)) + " ج.م"
                            : "");

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("اعتماد وصرف المرتب");
            confirm.setHeaderText(null);
            confirm.setContentText(confirmMsg);

            Optional<ButtonType> res = confirm.showAndWait();
            if (res.isEmpty() || res.get() != ButtonType.OK) {
                return;
            }

            LocalDate settleDate = entryDatePicker.getValue() != null ? entryDatePicker.getValue() : LocalDate.now();
            payrollService.settlePayrollForPeriod(worker.getId(), start, end, settleDate);

            loadPayrollEntries();
            handleCalculatePay();

            String msg = "تمت تصفية وصرف المرتب (" + numberFormat.format(Math.round(preview.netPay)) + " ج.م) لعدد "
                    + preview.unsettledShiftsCount + " وردية.";
            if (preview.remainingAdvance > 0) {
                msg += " وتم ترحيل سلفة متبقية (" + numberFormat.format(Math.round(preview.remainingAdvance)) + " ج.م).";
            }
            setStatus(msg, false);
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            setStatus(e.getMessage(), true);
        }
    }

    @FXML
    private void handlePrintPayslip() {
        Worker worker = workerComboBox.getValue();
        if (worker == null) {
            setStatus("يرجى اختيار العامل لطباعة كشف القبض.", true);
            return;
        }

        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start == null || end == null || end.isBefore(start)) {
            setStatus("يرجى تحديد فترة زمنية صحيحة.", true);
            return;
        }

        try {
            WorkerPayslipData slip = buildWorkerPayslipData(worker, start, end);
            netPayResultLabel.setText(numberFormat.format(Math.round(slip.netPay)) + " ج.م");
            BufferedImage img = renderPayslipImage(slip);
            openPayslipPreviewStage(img, slip.workerName);
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء تجهيز كشف القبض", e.getMessage());
        }
    }

    private WorkerPayslipData buildWorkerPayslipData(Worker worker, LocalDate start, LocalDate end) throws SQLException {
        List<Factory> factories = factoryDAO.getAll();
        Map<Integer, String> factoryNames = new HashMap<>();
        for (Factory f : factories) {
            factoryNames.put(f.getId(), f.getName() != null ? f.getName() : ("مصنع #" + f.getId()));
        }

        Map<Integer, List<String>> labelsByFactory = new LinkedHashMap<>();
        Map<Integer, Double> overtimeByFactory = new LinkedHashMap<>();
        int totalShifts = 0;
        double totalOvertimeHours = 0.0;

        List<DailyAttendance> allAtt = attendanceDAO.getAll();
        for (DailyAttendance att : allAtt) {
            if (att.getWorkerId() != worker.getId()) {
                continue;
            }
            LocalDate d = att.getAttendanceDate();
            if (d == null || d.isBefore(start) || d.isAfter(end)) {
                continue;
            }
            String status = att.getStatus() != null ? att.getStatus().toUpperCase() : "";
            if ("PRESENT".equals(status) || "LATE".equals(status)) {
                double ot = Math.max(0.0, att.getOvertimeHours());
                String shift = (att.getShiftName() != null && !att.getShiftName().isBlank())
                        ? att.getShiftName()
                        : DEFAULT_SHIFT;
                totalShifts++;
                totalOvertimeHours += ot;
                labelsByFactory.computeIfAbsent(att.getFactoryId(), k -> new ArrayList<>())
                        .add(d + " [" + shift + "]");
                overtimeByFactory.merge(att.getFactoryId(), ot, Double::sum);
            }
        }

        List<FactoryBreakdownRow> factoryRows = new ArrayList<>();
        for (Map.Entry<Integer, List<String>> entry : labelsByFactory.entrySet()) {
            int fId = entry.getKey();
            List<String> labels = new ArrayList<>(entry.getValue());
            labels.sort(String::compareTo);
            String fName = factoryNames.getOrDefault(fId, fId > 0 ? ("مصنع #" + fId) : "غير محدد");
            double fOt = overtimeByFactory.getOrDefault(fId, 0.0);
            factoryRows.add(new FactoryBreakdownRow(fName, labels.size(), fOt, labels));
        }

        PayrollService.PayrollBreakdown breakdown = payrollService.calculateBreakdown(worker.getId(), start, end);

        List<AdvanceItemRow> advanceRows = new ArrayList<>();
        double totalAdvances = 0.0;
        for (AdvanceAndPayroll item : breakdown.unsettledAdvances) {
            totalAdvances += item.getAmount();
            LocalDate d = item.getEntryDate() != null ? item.getEntryDate() : start;
            advanceRows.add(new AdvanceItemRow(d, item.getAmount()));
        }
        advanceRows.sort((a, b) -> a.date.compareTo(b.date));

        double dailyWage = worker.getDailyWage();
        double grossPay = breakdown.grossPay;
        double netPay = breakdown.netPay;
        double remainingAdvance = breakdown.remainingAdvance;

        String wName = worker.getFullName() != null && !worker.getFullName().isBlank()
                ? worker.getFullName().trim()
                : ("عامل #" + worker.getId());

        return new WorkerPayslipData(
                wName,
                start,
                end,
                dailyWage,
                totalShifts,
                breakdown.unsettledShiftsCount,
                breakdown.settledShiftsCount,
                totalOvertimeHours,
                grossPay,
                totalAdvances,
                netPay,
                remainingAdvance,
                breakdown.alreadySettledForPeriod,
                factoryRows,
                advanceRows
        );
    }

    private void openPayslipPreviewStage(BufferedImage payslipImage, String workerName) {
        Stage stage = new Stage();
        stage.setTitle("كشف قبض ومستحقات العامل — " + workerName);
        stage.initModality(Modality.APPLICATION_MODAL);
        Window owner = payrollTable.getScene() != null ? payrollTable.getScene().getWindow() : null;
        if (owner != null) {
            stage.initOwner(owner);
        }

        WritableImage fxImg = toFxImage(payslipImage);
        ImageView imageView = new ImageView(fxImg);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        imageView.setFitWidth(860);

        VBox imgContainer = new VBox(imageView);
        imgContainer.setAlignment(Pos.TOP_CENTER);
        imgContainer.setPadding(new Insets(12));
        imgContainer.setStyle("-fx-background-color: #e2e8f0;");

        ScrollPane scrollPane = new ScrollPane(imgContainer);
        scrollPane.setFitToWidth(true);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        Button btnPrintNow = new Button("طباعة الآن");
        btnPrintNow.getStyleClass().add("btn-primary");
        btnPrintNow.setMinWidth(Region.USE_PREF_SIZE);
        btnPrintNow.setOnAction(e -> printBufferedImage(payslipImage));

        Button btnSavePdf = new Button("حفظ كـ PDF");
        btnSavePdf.getStyleClass().add("btn-secondary");
        btnSavePdf.setMinWidth(Region.USE_PREF_SIZE);
        btnSavePdf.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("حفظ كشف القبض بصيغة PDF");
            String safeName = workerName.replaceAll("[\\\\/:*?\"<>|]", "_");
            chooser.setInitialFileName("قبض_" + safeName + ".pdf");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF File (*.pdf)", "*.pdf"));
            File file = chooser.showSaveDialog(stage);
            if (file != null) {
                try {
                    saveBufferedImageAsPdf(payslipImage, file.toPath());
                    setStatus("تم حفظ كشف القبض PDF: " + file.getAbsolutePath(), false);
                } catch (Exception ex) {
                    showError("خطأ أثناء حفظ PDF", ex.getMessage());
                }
            }
        });

        Button btnClose = new Button("إغلاق");
        btnClose.getStyleClass().add("btn-secondary");
        btnClose.setMinWidth(Region.USE_PREF_SIZE);
        btnClose.setOnAction(e -> stage.close());

        HBox actionsBar = new HBox(10, btnPrintNow, btnSavePdf, btnClose);
        actionsBar.setAlignment(Pos.CENTER_LEFT);
        actionsBar.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        VBox root = new VBox(12, scrollPane, actionsBar);
        root.setPadding(new Insets(14));
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        root.setStyle("-fx-background-color: #f8fafc;");

        Scene scene = new Scene(root, 920, 680);
        stage.setScene(scene);
        stage.showAndWait();
    }

    private BufferedImage renderPayslipImage(WorkerPayslipData slip) {
        int logicalWidth = 1280;
        int marginX = 36;
        int contentW = logicalWidth - marginX * 2;

        Font titleFont = new Font("Arial", Font.BOLD, 24);
        Font subFont = new Font("Arial", Font.PLAIN, 15);
        Font sectionFont = new Font("Arial", Font.BOLD, 16);
        Font metaFont = new Font("Arial", Font.BOLD, 14);
        Font headerFont = new Font("Arial", Font.BOLD, 14);
        Font cellFont = new Font("Arial", Font.PLAIN, 13);
        Font totalFont = new Font("Arial", Font.BOLD, 18);

        int wFName = 210;
        int wFShifts = 125;
        int wFOt = 115;
        int wFDates = contentW - (wFName + wFShifts + wFOt);

        // حساب ارتفاع الصفوف ديناميكياً قبل رسم الصورة
        BufferedImage probe = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D gProbe = probe.createGraphics();
        gProbe.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        List<Integer> factoryRowHeights = new ArrayList<>();
        int dynamicFactoryRowsHeight = 0;
        if (slip.factoryRows.isEmpty()) {
            factoryRowHeights.add(40);
            dynamicFactoryRowsHeight = 40;
        } else {
            for (FactoryBreakdownRow r : slip.factoryRows) {
                String datesText = r.shiftLabels.isEmpty() ? "-" : String.join(" ، ", r.shiftLabels);
                int linesCount = measureWrappedLines(gProbe, datesText, cellFont, wFDates - 24);
                int h = Math.max(40, linesCount * 20 + 14);
                factoryRowHeights.add(h);
                dynamicFactoryRowsHeight += h;
            }
        }

        int advRowsCount = Math.max(1, slip.advanceRows.size());
        int estimatedHeight = 560 + dynamicFactoryRowsHeight + advRowsCount * 42;
        gProbe.dispose();

        int pixelWidth = (int) Math.round(logicalWidth * RENDER_SCALE);
        int pixelHeight = (int) Math.round(estimatedHeight * RENDER_SCALE);

        BufferedImage img = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(RENDER_SCALE, RENDER_SCALE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, logicalWidth, estimatedHeight);

        int y = 36;
        g.setColor(new Color(15, 23, 42));
        drawRtlText(g, "كشف حساب وقبض عامل — " + slip.workerName, titleFont, marginX + contentW, y);

        g.setColor(new Color(71, 85, 105));
        drawLtrText(g, "Period: " + slip.startDate + " -> " + slip.endDate, subFont, marginX, y + 6);
        y += 38;

        int metaH = 78;
        g.setColor(new Color(241, 245, 249));
        g.fillRoundRect(marginX, y, contentW, metaH, 10, 10);
        g.setColor(new Color(203, 213, 225));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(marginX, y, contentW, metaH, 10, 10);

        int colW = contentW / 3;
        g.setColor(new Color(30, 41, 59));
        drawRtlText(g, "يومية العامل: " + numberFormat.format(slip.dailyWage) + " ج.م", metaFont, marginX + contentW - 16, y + 28);
        drawRtlText(g, "غير مصروف: " + slip.unsettledShiftsCount + " | مصروف: " + slip.settledShiftsCount, metaFont, marginX + colW * 2 - 16, y + 28);
        drawRtlText(g, "ساعات الإضافي: " + slip.totalOvertimeHours + " س", metaFont, marginX + colW - 16, y + 28);

        drawRtlText(g, "إجمالي الاستحقاق: " + numberFormat.format(Math.round(slip.grossPay)) + " ج.م", metaFont, marginX + contentW - 16, y + 58);
        drawRtlText(g, "إجمالي السلف المفتوحة: " + numberFormat.format(Math.round(slip.totalAdvances)) + " ج.م", metaFont, marginX + colW * 2 - 16, y + 58);
        drawRtlText(g, "صافي المستحق: " + numberFormat.format(Math.round(slip.netPay)) + " ج.م", metaFont, marginX + colW - 16, y + 58);

        y += metaH + 22;

        g.setColor(new Color(15, 23, 42));
        drawRtlText(g, "المصانع والورديات والأيام", sectionFont, marginX + contentW, y);
        y += 14;

        int xFName = marginX + contentW - wFName;
        int xFShifts = xFName - wFShifts;
        int xFOt = xFShifts - wFOt;
        int xFDates = marginX;

        int headerH = 38;
        g.setColor(new Color(30, 41, 59));
        g.fillRect(marginX, y, contentW, headerH);
        g.setColor(Color.WHITE);
        drawRtlText(g, "اسم المصنع", headerFont, xFName + wFName - 12, y + 24);
        drawRtlText(g, "الورديات / الأيام", headerFont, xFShifts + wFShifts - 12, y + 24);
        drawRtlText(g, "ساعات الإضافي", headerFont, xFOt + wFOt - 12, y + 24);
        drawRtlText(g, "أيام وورديات النزول", headerFont, xFDates + wFDates - 12, y + 24);
        y += headerH;

        if (slip.factoryRows.isEmpty()) {
            int rh = factoryRowHeights.get(0);
            g.setColor(Color.WHITE);
            g.fillRect(marginX, y, contentW, rh);
            g.setColor(new Color(203, 213, 225));
            g.drawRect(marginX, y, contentW, rh);
            g.setColor(new Color(15, 23, 42));
            drawRtlText(g, "لا يوجد حضور مسجل للعامل في هذه الفترة", cellFont, xFName + wFName - 12, y + 24);
            y += rh;
        } else {
            for (int i = 0; i < slip.factoryRows.size(); i++) {
                FactoryBreakdownRow r = slip.factoryRows.get(i);
                int rh = factoryRowHeights.get(i);
                String datesText = r.shiftLabels.isEmpty() ? "-" : String.join(" ، ", r.shiftLabels);

                g.setColor((i + 1) % 2 == 0 ? new Color(248, 250, 252) : Color.WHITE);
                g.fillRect(marginX, y, contentW, rh);
                g.setColor(new Color(203, 213, 225));
                g.drawRect(xFName, y, wFName, rh);
                g.drawRect(xFShifts, y, wFShifts, rh);
                g.drawRect(xFOt, y, wFOt, rh);
                g.drawRect(xFDates, y, wFDates, rh);

                g.setColor(new Color(15, 23, 42));
                drawRtlText(g, r.factoryName, cellFont, xFName + wFName - 12, y + 24);
                drawRtlText(g, r.shiftsCount + " وردية", cellFont, xFShifts + wFShifts - 12, y + 24);
                drawRtlText(g, r.overtimeHours + " س", cellFont, xFOt + wFOt - 12, y + 24);
                drawWrappedRtlText(g, datesText, cellFont, xFDates + wFDates - 12, y + 22, wFDates - 24, 20);

                y += rh;
            }
        }

        y += 22;

        g.setColor(new Color(15, 23, 42));
        drawRtlText(g, "تفاصيل وأيام السلف المفتوحة", sectionFont, marginX + contentW, y);
        y += 14;

        int wAdvDate = 260;
        int wAdvAmt = 220;
        int wAdvNote = contentW - (wAdvDate + wAdvAmt);

        int xAdvDate = marginX + contentW - wAdvDate;
        int xAdvAmt = xAdvDate - wAdvAmt;
        int xAdvNote = marginX;

        int advRowH = 38;
        g.setColor(new Color(30, 41, 59));
        g.fillRect(marginX, y, contentW, advRowH);
        g.setColor(Color.WHITE);
        drawRtlText(g, "يوم / تاريخ السلفة", headerFont, xAdvDate + wAdvDate - 12, y + 24);
        drawRtlText(g, "قيمة السلفة", headerFont, xAdvAmt + wAdvAmt - 12, y + 24);
        drawRtlText(g, "البيان", headerFont, xAdvNote + wAdvNote - 12, y + 24);
        y += advRowH;

        if (slip.advanceRows.isEmpty()) {
            g.setColor(Color.WHITE);
            g.fillRect(marginX, y, contentW, advRowH);
            g.setColor(new Color(203, 213, 225));
            g.drawRect(marginX, y, contentW, advRowH);
            g.setColor(new Color(15, 23, 42));
            drawRtlText(g, "لا توجد سلف مفتوحة في هذه الفترة", cellFont, xAdvDate + wAdvDate - 12, y + 24);
            y += advRowH;
        } else {
            int idx = 1;
            for (AdvanceItemRow adv : slip.advanceRows) {
                g.setColor(idx % 2 == 0 ? new Color(248, 250, 252) : Color.WHITE);
                g.fillRect(marginX, y, contentW, advRowH);
                g.setColor(new Color(203, 213, 225));
                g.drawRect(xAdvDate, y, wAdvDate, advRowH);
                g.drawRect(xAdvAmt, y, wAdvAmt, advRowH);
                g.drawRect(xAdvNote, y, wAdvNote, advRowH);

                g.setColor(new Color(15, 23, 42));
                drawLtrText(g, adv.date.toString(), cellFont, xAdvDate + 14, y + 24);
                drawRtlText(g, numberFormat.format(adv.amount) + " ج.م", cellFont, xAdvAmt + wAdvAmt - 12, y + 24);
                drawRtlText(g, "سلفة نقدية مفتوحة", cellFont, xAdvNote + wAdvNote - 12, y + 24);

                y += advRowH;
                idx++;
            }
        }

        y += 24;
        g.setColor(new Color(15, 118, 110));
        drawRtlText(g,
                "صافي المستحق للعامل بعد خصم السلف: " + numberFormat.format(Math.round(slip.netPay)) + " ج.م",
                totalFont,
                marginX + contentW,
                y + 18);

        if (slip.remainingAdvance > 0) {
            y += 32;
            g.setColor(new Color(185, 28, 28));
            drawRtlText(g,
                    "سلفة متبقية مُرحّلة للفترة القادمة: " + numberFormat.format(Math.round(slip.remainingAdvance)) + " ج.م",
                    metaFont,
                    marginX + contentW,
                    y + 16);
        }
        y += 46;

        g.dispose();
        int finalPixelHeight = Math.min(pixelHeight, (int) Math.round(Math.max(480, y + 24) * RENDER_SCALE));
        return img.getSubimage(0, 0, pixelWidth, finalPixelHeight);
    }

    private int measureWrappedLines(Graphics2D g, String text, Font font, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 10) {
            return 1;
        }
        AttributedString styled = new AttributedString(text);
        styled.addAttribute(TextAttribute.FONT, font);
        FontRenderContext frc = g.getFontRenderContext();
        LineBreakMeasurer measurer = new LineBreakMeasurer(styled.getIterator(), frc);
        int lines = 0;
        while (measurer.getPosition() < text.length()) {
            measurer.nextLayout(maxWidth);
            lines++;
        }
        return Math.max(1, lines);
    }

    private void drawWrappedRtlText(Graphics2D g,
                                      String text,
                                      Font font,
                                      int rightX,
                                      int firstBaselineY,
                                      int maxWidth,
                                      int lineSpacing) {
        if (text == null || text.isEmpty()) {
            return;
        }
        AttributedString styled = new AttributedString(text);
        styled.addAttribute(TextAttribute.FONT, font);
        FontRenderContext frc = g.getFontRenderContext();
        LineBreakMeasurer measurer = new LineBreakMeasurer(styled.getIterator(), frc);
        int curY = firstBaselineY;
        while (measurer.getPosition() < text.length()) {
            TextLayout layout = measurer.nextLayout(maxWidth);
            layout.draw(g, (float) (rightX - layout.getAdvance()), curY);
            curY += lineSpacing;
        }
    }

    private void printBufferedImage(BufferedImage image) {
        PrinterJob job = PrinterJob.getPrinterJob();
        if (!job.printDialog()) {
            return;
        }
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) graphics;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            double availW = pageFormat.getImageableWidth();
            double availH = pageFormat.getImageableHeight();
            double scale = Math.min(availW / image.getWidth(), availH / image.getHeight());
            double drawW = image.getWidth() * scale;
            double drawH = image.getHeight() * scale;
            double x = pageFormat.getImageableX() + (availW - drawW) / 2.0;
            double y = pageFormat.getImageableY() + 10.0;

            g2.drawImage(image, (int) Math.round(x), (int) Math.round(y),
                    (int) Math.round(drawW), (int) Math.round(drawH), null);
            return Printable.PAGE_EXISTS;
        });

        try {
            job.print();
            setStatus("تم إرسال كشف القبض إلى الطابعة بنجاح.", false);
        } catch (PrinterException ex) {
            showError("خطأ أثناء الطباعة", ex.getMessage());
        }
    }

    private void saveBufferedImageAsPdf(BufferedImage img, Path targetPdf) throws IOException {
        int imgW = img.getWidth();
        int imgH = img.getHeight();
        byte[] rawRgb = new byte[imgW * imgH * 3];
        int ptr = 0;
        for (int y = 0; y < imgH; y++) {
            for (int x = 0; x < imgW; x++) {
                int rgb = img.getRGB(x, y);
                rawRgb[ptr++] = (byte) ((rgb >>> 16) & 0xFF);
                rawRgb[ptr++] = (byte) ((rgb >>> 8) & 0xFF);
                rawRgb[ptr++] = (byte) (rgb & 0xFF);
            }
        }

        byte[] compressedRgb = deflateBytes(rawRgb);

        double pageW = 595.0;
        double pageH = 842.0;
        double margin = 20.0;
        double scale = Math.min((pageW - 2 * margin) / imgW, (pageH - 2 * margin) / imgH);
        double drawW = imgW * scale;
        double drawH = imgH * scale;
        double drawX = (pageW - drawW) / 2.0;
        double drawY = pageH - margin - drawH;

        String contentStream = String.format(Locale.US,
                "q %.2f 0 0 %.2f %.2f %.2f cm /Im0 Do Q\n",
                drawW, drawH, drawX, drawY);
        byte[] contentBytes = contentStream.getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);

        writeAscii(pdf, "%PDF-1.4\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, String.format(Locale.US,
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.2f %.2f] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
                pageW, pageH));

        offsets.add(pdf.size());
        writeAscii(pdf, String.format(Locale.US,
                "4 0 obj\n<< /Type /XObject /Subtype /Image /Width %d /Height %d /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length %d >>\nstream\n",
                imgW, imgH, compressedRgb.length));
        pdf.write(compressedRgb);
        writeAscii(pdf, "\nendstream\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, String.format(Locale.US,
                "5 0 obj\n<< /Length %d >>\nstream\n", contentBytes.length));
        pdf.write(contentBytes);
        writeAscii(pdf, "endstream\nendobj\n");

        int xrefStart = pdf.size();
        writeAscii(pdf, "xref\n0 " + offsets.size() + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            writeAscii(pdf, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }
        writeAscii(pdf, String.format(Locale.US,
                "trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n",
                offsets.size(), xrefStart));

        Path parent = targetPdf.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(targetPdf, pdf.toByteArray());
    }

    private byte[] deflateBytes(byte[] input) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(input);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(input.length);
            byte[] buffer = new byte[4096];
            while (!deflater.finished()) {
                int count = deflater.deflate(buffer);
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.US_ASCII));
    }

    private void drawRtlText(Graphics2D g, String text, Font font, int rightX, int baselineY) {
        if (text == null || text.isEmpty()) return;
        g.setFont(font);
        TextLayout layout = new TextLayout(text, font, g.getFontRenderContext());
        layout.draw(g, (float) (rightX - layout.getAdvance()), baselineY);
    }

    private void drawLtrText(Graphics2D g, String text, Font font, int leftX, int baselineY) {
        if (text == null || text.isEmpty()) return;
        g.setFont(font);
        TextLayout layout = new TextLayout(text, font, g.getFontRenderContext());
        layout.draw(g, leftX, baselineY);
    }

    private WritableImage toFxImage(BufferedImage awtImg) {
        WritableImage fxImg = new WritableImage(awtImg.getWidth(), awtImg.getHeight());
        PixelWriter writer = fxImg.getPixelWriter();
        for (int y = 0; y < awtImg.getHeight(); y++) {
            for (int x = 0; x < awtImg.getWidth(); x++) {
                writer.setArgb(x, y, awtImg.getRGB(x, y));
            }
        }
        return fxImg;
    }

    @FXML
    private void handleDeleteEntry() {
        if (selectedEntry == null || "PAYROLL".equalsIgnoreCase(selectedEntry.getEntryType())) {
            setStatus("يرجى اختيار سلفة لحذفها.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("تأكيد الحذف");
        confirm.setHeaderText(null);
        confirm.setContentText("هل أنت متأكد من حذف السلفة رقم #" + selectedEntry.getId() + "؟");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (payrollDAO.delete(selectedEntry.getId())) {
                loadPayrollEntries();
                handleClear();
                setStatus("تم حذف السلفة.", false);
            } else {
                setStatus("تعذر حذف السلفة.", true);
            }
        } catch (SQLException e) {
            showError("خطأ في قاعدة البيانات", e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        workerComboBox.getSelectionModel().clearSelection();
        advanceAmountField.clear();
        entryDatePicker.setValue(LocalDate.now());
        netPayResultLabel.setText("0 ج.م");
        if (workerDetailsSummaryLabel != null) {
            workerDetailsSummaryLabel.setText("اختر عاملاً لعرض المصانع التي نزلها والورديات والأيام والسُلف");
        }
        payrollTable.getSelectionModel().clearSelection();
        selectedEntry = null;
        btnDeleteEntry.setDisable(true);
        setStatus("", false);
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

    private static class FactoryBreakdownRow {
        private final String factoryName;
        private final int shiftsCount;
        private final double overtimeHours;
        private final List<String> shiftLabels;

        private FactoryBreakdownRow(String factoryName, int shiftsCount, double overtimeHours, List<String> shiftLabels) {
            this.factoryName = factoryName;
            this.shiftsCount = shiftsCount;
            this.overtimeHours = overtimeHours;
            this.shiftLabels = shiftLabels;
        }
    }

    private static class AdvanceItemRow {
        private final LocalDate date;
        private final double amount;

        private AdvanceItemRow(LocalDate date, double amount) {
            this.date = date;
            this.amount = amount;
        }
    }

    private static class WorkerPayslipData {
        private final String workerName;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final double dailyWage;
        private final int totalShifts;
        private final int unsettledShiftsCount;
        private final int settledShiftsCount;
        private final double totalOvertimeHours;
        private final double grossPay;
        private final double totalAdvances;
        private final double netPay;
        private final double remainingAdvance;
        private final boolean alreadySettledForPeriod;
        private final List<FactoryBreakdownRow> factoryRows;
        private final List<AdvanceItemRow> advanceRows;

        private WorkerPayslipData(String workerName,
                                LocalDate startDate,
                                LocalDate endDate,
                                double dailyWage,
                                int totalShifts,
                                int unsettledShiftsCount,
                                int settledShiftsCount,
                                double totalOvertimeHours,
                                double grossPay,
                                double totalAdvances,
                                double netPay,
                                double remainingAdvance,
                                boolean alreadySettledForPeriod,
                                List<FactoryBreakdownRow> factoryRows,
                                List<AdvanceItemRow> advanceRows) {
            this.workerName = workerName;
            this.startDate = startDate;
            this.endDate = endDate;
            this.dailyWage = dailyWage;
            this.totalShifts = totalShifts;
            this.unsettledShiftsCount = unsettledShiftsCount;
            this.settledShiftsCount = settledShiftsCount;
            this.totalOvertimeHours = totalOvertimeHours;
            this.grossPay = grossPay;
            this.totalAdvances = totalAdvances;
            this.netPay = netPay;
            this.remainingAdvance = remainingAdvance;
            this.alreadySettledForPeriod = alreadySettledForPeriod;
            this.factoryRows = factoryRows;
            this.advanceRows = advanceRows;
        }
    }
}