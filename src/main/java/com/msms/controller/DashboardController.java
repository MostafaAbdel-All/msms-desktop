package com.msms.controller;

import com.msms.app.SceneManager;
import com.msms.dao.AdvanceAndPayrollDAO;
import com.msms.dao.DailyAttendanceDAO;
import com.msms.dao.FactoryDAO;
import com.msms.dao.TransportRouteDAO;
import com.msms.dao.WorkerDAO;
import com.msms.model.AdvanceAndPayroll;
import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.TransportRoute;
import com.msms.model.Worker;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardController {

    private static final double STANDARD_SHIFT_HOURS = 8.0;

    @FXML private Button btnDashboard;
    @FXML private Button btnFactories;
    @FXML private Button btnWorkers;
    @FXML private Button btnTransport;
    @FXML private Button btnAttendance;
    @FXML private Button btnPayroll;
    @FXML private Button btnBilling;
    @FXML private Button btnSecurity;
    @FXML private Button btnLogout;
    @FXML private Button btnNotifications;
    @FXML private Button btnQuickAttendance;

    @FXML private Label userFullNameArLabel;
    @FXML private Label userFullNameEnLabel;
    @FXML private Label userRoleBadgeLabel;
    @FXML private Label dateLabel;

    @FXML private Label activeWorkersValueLabel;
    @FXML private Label workersDeltaLabel;
    @FXML private Label attendanceRateLabel;
    @FXML private Label attendancePresentCountLabel;
    @FXML private ProgressBar attendanceProgressBar;
    @FXML private Label monthlyAdvancesLabel;
    @FXML private Label monthlyWagesLabel;
    @FXML private Label monthlyTransportCostLabel;
    @FXML private Label monthlyNetProfitLabel;

    @FXML private BarChart<String, Number> factoryAttendanceChart;
    @FXML private VBox recentActivitiesBox;

    @FXML private TableView<DeploymentRow> deploymentTable;
    @FXML private TableColumn<DeploymentRow, String> colFactoryName;
    @FXML private TableColumn<DeploymentRow, String> colRequiredWorkers;
    @FXML private TableColumn<DeploymentRow, String> colPresentWorkers;
    @FXML private TableColumn<DeploymentRow, String> colCoverageRate;
    @FXML private TableColumn<DeploymentRow, String> colTransportRoute;
    @FXML private TableColumn<DeploymentRow, String> colStatus;

    @FXML private StackPane contentArea;
    @FXML private ScrollPane overviewScrollPane;

    private final FactoryDAO factoryDAO = new FactoryDAO();
    private final WorkerDAO workerDAO = new WorkerDAO();
    private final DailyAttendanceDAO attendanceDAO = new DailyAttendanceDAO();
    private final AdvanceAndPayrollDAO payrollDAO = new AdvanceAndPayrollDAO();
    private final TransportRouteDAO transportRouteDAO = new TransportRouteDAO();

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @FXML
    public void initialize() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", new Locale("ar"));
        dateLabel.setText(LocalDate.now().format(formatter));

        setupDeploymentTableColumns();
        refreshDashboard();
        setActiveNav(btnDashboard);
    }

    public void refreshDashboard() {
        List<Factory> factories = safeGetFactories();
        List<Worker> workers = safeGetWorkers();
        List<DailyAttendance> todayAttendance = safeGetAttendanceByDate(LocalDate.now());
        List<DailyAttendance> allAttendance = safeGetAllAttendance();
        List<AdvanceAndPayroll> payrollEntries = safeGetAllPayrollEntries();
        List<TransportRoute> routes = safeGetAllRoutes();

        updateKpis(factories, workers, todayAttendance, allAttendance, payrollEntries, routes);
        updateChart(factories, workers, todayAttendance);
        updateRecentActivities(factories, workers, todayAttendance, payrollEntries, routes);
        updateDeploymentTable(factories, workers, todayAttendance, routes);
    }

    private void updateKpis(List<Factory> factories,
                            List<Worker> workers,
                            List<DailyAttendance> todayAttendance,
                            List<DailyAttendance> allAttendance,
                            List<AdvanceAndPayroll> payrollEntries,
                            List<TransportRoute> routes) {
        int activeWorkersCount = 0;
        for (Worker w : workers) {
            if (w.isActive()) {
                activeWorkersCount++;
            }
        }
        activeWorkersValueLabel.setText(activeWorkersCount + " عامل");
        workersDeltaLabel.setText(activeWorkersCount > 0 ? ("+" + activeWorkersCount + " ↗") : "0");

        int presentTodayCount = 0;
        for (DailyAttendance att : todayAttendance) {
            String st = att.getStatus() != null ? att.getStatus().toUpperCase(Locale.ROOT) : "";
            if ("PRESENT".equals(st) || "LATE".equals(st)) {
                presentTodayCount++;
            }
        }

        double rate = activeWorkersCount > 0
                ? Math.min(1.0, (double) presentTodayCount / activeWorkersCount)
                : 0.0;
        attendanceRateLabel.setText(String.format(Locale.US, "%.1f%%", rate * 100.0));
        attendancePresentCountLabel.setText("(" + presentTodayCount + " حاضر)");
        attendanceProgressBar.setProgress(rate);

        YearMonth currentMonth = YearMonth.now();
        double monthlyAdvances = 0.0;
        for (AdvanceAndPayroll entry : payrollEntries) {
            if (entry.getEntryDate() != null && YearMonth.from(entry.getEntryDate()).equals(currentMonth)) {
                String type = entry.getEntryType() != null ? entry.getEntryType().toUpperCase(Locale.ROOT) : "";
                if ("ADVANCE".equals(type)) {
                    monthlyAdvances += entry.getAmount();
                }
            }
        }
        monthlyAdvancesLabel.setText(currencyFormat.format(Math.round(monthlyAdvances)) + " ج.م");

        double monthlyRevenue = 0.0;
        double monthlyWages = 0.0;
        double monthlyTransportCost = 0.0;

        Map<Integer, Factory> factoryMap = new HashMap<>();
        for (Factory f : factories) {
            factoryMap.put(f.getId(), f);
        }
        Map<Integer, Worker> workerMap = new HashMap<>();
        for (Worker w : workers) {
            workerMap.put(w.getId(), w);
        }
        Map<Integer, Double> routeCostPerPassenger = new HashMap<>();
        for (TransportRoute r : routes) {
            double perPassenger = r.getCostPerPassenger();
            if (perPassenger <= 0.0 && r.getPassengerCount() > 0 && r.getDailyCost() > 0.0) {
                perPassenger = r.getDailyCost() / r.getPassengerCount();
            }
            routeCostPerPassenger.put(r.getId(), Math.max(0.0, perPassenger));
        }

        for (DailyAttendance att : allAttendance) {
            if (att.getAttendanceDate() == null || !YearMonth.from(att.getAttendanceDate()).equals(currentMonth)) {
                continue;
            }
            String st = att.getStatus() != null ? att.getStatus().toUpperCase(Locale.ROOT) : "";
            if (!"PRESENT".equals(st) && !"LATE".equals(st)) {
                continue;
            }

            double overtimeHours = Math.max(0.0, att.getOvertimeHours());

            Factory f = factoryMap.get(att.getFactoryId());
            if (f != null) {
                double dailyBilling = Math.max(0.0, f.getDailyBillingRate());
                double hourlyBilling = dailyBilling / STANDARD_SHIFT_HOURS;
                monthlyRevenue += dailyBilling + (overtimeHours * hourlyBilling);
            }

            Worker w = workerMap.get(att.getWorkerId());
            if (w != null) {
                double dailyWage = Math.max(0.0, w.getDailyWage());
                double hourlyWage = dailyWage / STANDARD_SHIFT_HOURS;
                monthlyWages += dailyWage + (overtimeHours * hourlyWage);
            }

            if (att.isUsedTransport()) {
                int routeId = att.getTransportRouteId();
                if (routeId <= 0 && w != null) {
                    routeId = w.getTransportRouteId();
                }
                monthlyTransportCost += routeCostPerPassenger.getOrDefault(routeId, 0.0);
            }
        }

        double netProfit = monthlyRevenue - monthlyWages - monthlyTransportCost - monthlyAdvances;

        if (monthlyWagesLabel != null) {
            monthlyWagesLabel.setText(currencyFormat.format(Math.round(monthlyWages)) + " ج.م");
        }
        if (monthlyTransportCostLabel != null) {
            monthlyTransportCostLabel.setText(currencyFormat.format(Math.round(monthlyTransportCost)) + " ج.م");
        }
        monthlyNetProfitLabel.setText(currencyFormat.format(Math.round(netProfit)) + " ج.م");
    }

    private void updateChart(List<Factory> factories,
                             List<Worker> workers,
                             List<DailyAttendance> todayAttendance) {
        factoryAttendanceChart.getData().clear();

        XYChart.Series<String, Number> presentSeries = new XYChart.Series<>();
        presentSeries.setName("الحضور الفعلي");

        XYChart.Series<String, Number> assignedSeries = new XYChart.Series<>();
        assignedSeries.setName("العمال المسجلون");

        for (Factory factory : factories) {
            int assignedCount = 0;
            for (Worker w : workers) {
                if (w.isActive() && w.getFactoryId() == factory.getId()) {
                    assignedCount++;
                }
            }

            int presentCount = 0;
            for (DailyAttendance att : todayAttendance) {
                String st = att.getStatus() != null ? att.getStatus().toUpperCase(Locale.ROOT) : "";
                if (att.getFactoryId() == factory.getId() && ("PRESENT".equals(st) || "LATE".equals(st))) {
                    presentCount++;
                }
            }

            String label = factory.getName() != null ? factory.getName() : ("Factory #" + factory.getId());
            presentSeries.getData().add(new XYChart.Data<>(label, presentCount));
            assignedSeries.getData().add(new XYChart.Data<>(label, assignedCount));
        }

        factoryAttendanceChart.getData().addAll(presentSeries, assignedSeries);
    }

    private void updateRecentActivities(List<Factory> factories,
                                        List<Worker> workers,
                                        List<DailyAttendance> todayAttendance,
                                        List<AdvanceAndPayroll> payrollEntries,
                                        List<TransportRoute> routes) {
        recentActivitiesBox.getChildren().clear();

        if (!todayAttendance.isEmpty()) {
            DailyAttendance latestAtt = todayAttendance.get(0);
            String factoryName = resolveFactoryName(factories, latestAtt.getFactoryId());
            String workerName = resolveWorkerName(workers, latestAtt.getWorkerId());
            int routeId = latestAtt.getTransportRouteId();
            if (routeId <= 0) {
                Worker w = findWorker(workers, latestAtt.getWorkerId());
                if (w != null) {
                    routeId = w.getTransportRouteId();
                }
            }
            String routeInfo = latestAtt.isUsedTransport() && routeId > 0
                    ? " — " + resolveRouteName(routes, routeId)
                    : "";
            recentActivitiesBox.getChildren().add(
                    createActivityItem("حضور اليوم: " + workerName + " (" + factoryName + ")" + routeInfo,
                            "نشط", "badge-success")
            );
        }

        if (!payrollEntries.isEmpty()) {
            AdvanceAndPayroll latestEntry = payrollEntries.get(0);
            String workerName = resolveWorkerName(workers, latestEntry.getWorkerId());
            String typeLabel = "ADVANCE".equalsIgnoreCase(latestEntry.getEntryType()) ? "سلفة" : "حركة مالية";
            recentActivitiesBox.getChildren().add(
                    createActivityItem(typeLabel + " (" + currencyFormat.format(Math.round(latestEntry.getAmount())) + " ج.م)",
                            workerName, "badge-warning")
            );
        }

        if (!routes.isEmpty()) {
            TransportRoute latestRoute = routes.get(0);
            String perPassengerInfo = latestRoute.getCostPerPassenger() > 0
                    ? " (" + currencyFormat.format(Math.round(latestRoute.getCostPerPassenger())) + " ج.م/فرد)"
                    : "";
            recentActivitiesBox.getChildren().add(
                    createActivityItem("خط نقل: " + latestRoute.getRouteName() + perPassengerInfo,
                            latestRoute.isActive() ? "نشط" : "متوقف",
                            latestRoute.isActive() ? "badge-success" : "badge-danger")
            );
        }

        if (recentActivitiesBox.getChildren().isEmpty()) {
            recentActivitiesBox.getChildren().add(
                    createActivityItem("لا توجد حركات مسجلة بعد في قاعدة البيانات", "جاهز", "badge-success")
            );
        }
    }

    private void setupDeploymentTableColumns() {
        colFactoryName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().factoryName));
        colRequiredWorkers.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().requiredWorkers));
        colPresentWorkers.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().presentWorkers));
        colCoverageRate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().coverageRate));
        colTransportRoute.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().transportRoute));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status));

        colStatus.setCellFactory(column -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null || status.isBlank()) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(status);
                badge.getStyleClass().removeAll("badge-success", "badge-warning", "badge-danger");
                if ("متوقف".equals(status) || "منخفض".equals(status)) {
                    badge.getStyleClass().add("badge-danger");
                } else if ("جزئي".equals(status)) {
                    badge.getStyleClass().add("badge-warning");
                } else {
                    badge.getStyleClass().add("badge-success");
                }
                setGraphic(badge);
                setText(null);
            }
        });
    }

    private void updateDeploymentTable(List<Factory> factories,
                                       List<Worker> workers,
                                       List<DailyAttendance> todayAttendance,
                                       List<TransportRoute> routes) {
        ObservableList<DeploymentRow> rows = FXCollections.observableArrayList();

        for (Factory factory : factories) {
            int assignedWorkers = 0;
            int linkedRouteId = 0;
            for (Worker w : workers) {
                if (w.isActive() && w.getFactoryId() == factory.getId()) {
                    assignedWorkers++;
                    if (linkedRouteId == 0 && w.getTransportRouteId() > 0) {
                        linkedRouteId = w.getTransportRouteId();
                    }
                }
            }

            int presentCount = 0;
            for (DailyAttendance att : todayAttendance) {
                String st = att.getStatus() != null ? att.getStatus().toUpperCase(Locale.ROOT) : "";
                if (att.getFactoryId() == factory.getId()) {
                    if (att.isUsedTransport() && att.getTransportRouteId() > 0) {
                        linkedRouteId = att.getTransportRouteId();
                    }
                    if ("PRESENT".equals(st) || "LATE".equals(st)) {
                        presentCount++;
                    }
                }
            }

            int coverage = assignedWorkers > 0
                    ? (int) Math.min(100, Math.round((presentCount * 100.0) / assignedWorkers))
                    : 0;

            String routeName = resolveRouteName(routes, linkedRouteId);
            String statusText;
            if (!factory.isActive()) {
                statusText = "متوقف";
            } else if (coverage >= 80 && presentCount > 0) {
                statusText = "نشط";
            } else if (presentCount > 0) {
                statusText = "جزئي";
            } else {
                statusText = "منخفض";
            }

            rows.add(new DeploymentRow(
                    factory.getName() != null ? factory.getName() : ("Factory #" + factory.getId()),
                    String.valueOf(assignedWorkers),
                    String.valueOf(presentCount),
                    coverage + "%",
                    routeName,
                    statusText
            ));
        }

        deploymentTable.setItems(rows);
    }

    private HBox createActivityItem(String text, String badgeText, String badgeStyleClass) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("dash-activity-row");

        Label titleLabel = new Label(text);
        titleLabel.setStyle("-fx-text-fill: #1E293B; -fx-font-size: 13px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label(badgeText);
        badge.getStyleClass().add(badgeStyleClass);

        row.getChildren().addAll(titleLabel, spacer, badge);
        return row;
    }

    private Worker findWorker(List<Worker> workers, int workerId) {
        for (Worker w : workers) {
            if (w.getId() == workerId) {
                return w;
            }
        }
        return null;
    }

    private String resolveFactoryName(List<Factory> factories, int factoryId) {
        for (Factory f : factories) {
            if (f.getId() == factoryId && f.getName() != null) {
                return f.getName();
            }
        }
        return "مصنع #" + factoryId;
    }

    private String resolveWorkerName(List<Worker> workers, int workerId) {
        for (Worker w : workers) {
            if (w.getId() == workerId && w.getFullName() != null) {
                return w.getFullName();
            }
        }
        return "عامل #" + workerId;
    }

    private String resolveRouteName(List<TransportRoute> routes, int routeId) {
        for (TransportRoute r : routes) {
            if (r.getId() == routeId && r.getRouteName() != null) {
                return r.getRouteName();
            }
        }
        return "غير محدد";
    }

    private List<Factory> safeGetFactories() {
        try {
            return factoryDAO.getAll();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<Worker> safeGetWorkers() {
        try {
            return workerDAO.getAll();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<DailyAttendance> safeGetAttendanceByDate(LocalDate date) {
        try {
            return attendanceDAO.getByDate(date);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<DailyAttendance> safeGetAllAttendance() {
        try {
            return attendanceDAO.getAll();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<AdvanceAndPayroll> safeGetAllPayrollEntries() {
        try {
            return payrollDAO.getAll();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<TransportRoute> safeGetAllRoutes() {
        try {
            return transportRouteDAO.getAll();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private void setActiveNav(Button activeButton) {
        Button[] allNavs = {
                btnDashboard, btnFactories, btnWorkers, btnTransport,
                btnAttendance, btnPayroll, btnBilling, btnSecurity
        };
        for (Button btn : allNavs) {
            btn.getStyleClass().removeAll("nav-button", "nav-button-active");
            btn.getStyleClass().add(btn == activeButton ? "nav-button-active" : "nav-button");
        }
    }

    @FXML
    private void handleShowOverview() {
        setActiveNav(btnDashboard);
        refreshDashboard();
        contentArea.getChildren().setAll(overviewScrollPane);
    }

    @FXML
    private void handleOpenFactories() {
        setActiveNav(btnFactories);
        loadSubView("/fxml/factories.fxml", "إدارة المصانع | Factories");
    }

    @FXML
    private void handleOpenWorkers() {
        setActiveNav(btnWorkers);
        loadSubView("/fxml/workers.fxml", "سجل العمال | Workers Directory");
    }

    @FXML
    private void handleOpenTransport() {
        setActiveNav(btnTransport);
        loadSubView("/fxml/transport.fxml", "خطوط النقل | Transport");
    }

    @FXML
    private void handleOpenAttendance() {
        setActiveNav(btnAttendance);
        loadSubView("/fxml/attendance.fxml", "الحضور اليومي | Daily Attendance");
    }

    @FXML
    private void handleOpenPayroll() {
        setActiveNav(btnPayroll);
        loadSubView("/fxml/payroll.fxml", "المرتبات والسلف | Payroll & Advances");
    }

    @FXML
    private void handleOpenBilling() {
        setActiveNav(btnBilling);
        loadSubView("/fxml/billing.fxml", "الفواتير والأرباح | Billing & Invoices");
    }

    @FXML
    private void handleOpenSecurity() {
        setActiveNav(btnSecurity);
        loadSubView("/fxml/security.fxml", "إعدادات الأمان | Security & Roles");
    }

    @FXML
    private void handleShowNotifications() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("التنبيهات");
        alert.setHeaderText(null);
        alert.setContentText("لا توجد تنبيهات جديدة حالياً.");
        alert.showAndWait();
    }

    @FXML
    private void handleLogout() {
        try {
            SceneManager.switchScene("/fxml/login.fxml", "تسجيل الدخول - MSMS");
        } catch (Throwable ex) {
            System.err.println("[DashboardController] SceneManager logout failed, using fallback:");
            ex.printStackTrace();
            try {
                URL loginUrl = getClass().getResource("/fxml/login.fxml");
                if (loginUrl == null) {
                    showAlert(Alert.AlertType.ERROR, "خطأ", "لم يتم العثور على ملف /fxml/login.fxml");
                    return;
                }
                Parent loginRoot = FXMLLoader.load(loginUrl);
                Stage stage = (Stage) btnLogout.getScene().getWindow();
                Scene scene = new Scene(loginRoot);

                URL cssUrl = getClass().getResource("/css/styles.css");
                if (cssUrl != null) {
                    scene.getStylesheets().add(cssUrl.toExternalForm());
                }

                stage.setScene(scene);
                stage.setTitle("تسجيل الدخول - MSMS");
                stage.show();
            } catch (Exception e) {
                e.printStackTrace();
                showAlert(Alert.AlertType.ERROR, "خطأ في تسجيل الخروج", "تعذر فتح شاشة الدخول: " + e.getMessage());
            }
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void loadSubView(String fxmlPath, String title) {
        URL resource = getClass().getResource(fxmlPath);
        if (resource == null) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("شاشة قيد التطوير");
            alert.setHeaderText(title);
            alert.setContentText("الملف " + fxmlPath + " لم يُضف بعد في النسخة المحلية.");
            alert.showAndWait();
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Parent view = loader.load();
            contentArea.getChildren().setAll(view);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("خطأ في التحميل");
            alert.setHeaderText(null);
            alert.setContentText("تعذر فتح الشاشة: " + e.getMessage());
            alert.showAndWait();
        }
    }

    public static class DeploymentRow {
        private final String factoryName;
        private final String requiredWorkers;
        private final String presentWorkers;
        private final String coverageRate;
        private final String transportRoute;
        private final String status;

        public DeploymentRow(String factoryName, String requiredWorkers, String presentWorkers,
                             String coverageRate, String transportRoute, String status) {
            this.factoryName = factoryName;
            this.requiredWorkers = requiredWorkers;
            this.presentWorkers = presentWorkers;
            this.coverageRate = coverageRate;
            this.transportRoute = transportRoute;
            this.status = status;
        }
    }
}