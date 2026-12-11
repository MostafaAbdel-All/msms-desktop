package com.msms.service;

import com.msms.config.DatabaseConnection;
import com.msms.dao.AdvanceAndPayrollDAO;
import com.msms.dao.DailyAttendanceDAO;
import com.msms.dao.WorkerDAO;
import com.msms.model.AdvanceAndPayroll;
import com.msms.model.DailyAttendance;
import com.msms.model.Worker;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PayrollService {

    public static class SettledPeriodRecord {
        public final int id;
        public final int workerId;
        public final LocalDate startDate;
        public final LocalDate endDate;
        public final LocalDate settledDate;
        public final int settledShiftsCount;
        public final double netPaid;
        public final double carryoverAdvance;

        public SettledPeriodRecord(int id,
                                   int workerId,
                                   LocalDate startDate,
                                   LocalDate endDate,
                                   LocalDate settledDate,
                                   int settledShiftsCount,
                                   double netPaid,
                                   double carryoverAdvance) {
            this.id = id;
            this.workerId = workerId;
            this.startDate = startDate;
            this.endDate = endDate;
            this.settledDate = settledDate;
            this.settledShiftsCount = settledShiftsCount;
            this.netPaid = netPaid;
            this.carryoverAdvance = carryoverAdvance;
        }
    }

    public static class PayrollBreakdown {
        public final double grossPay;
        public final double openAdvances;
        public final double netPay;
        public final double remainingAdvance;
        public final int unsettledShiftsCount;
        public final int settledShiftsCount;
        public final boolean alreadySettledForPeriod;
        public final List<AdvanceAndPayroll> unsettledAdvances;

        public PayrollBreakdown(double grossPay,
                                double openAdvances,
                                double netPay,
                                double remainingAdvance,
                                int unsettledShiftsCount,
                                int settledShiftsCount,
                                boolean alreadySettledForPeriod,
                                List<AdvanceAndPayroll> unsettledAdvances) {
            this.grossPay = grossPay;
            this.openAdvances = openAdvances;
            this.netPay = netPay;
            this.remainingAdvance = remainingAdvance;
            this.unsettledShiftsCount = unsettledShiftsCount;
            this.settledShiftsCount = settledShiftsCount;
            this.alreadySettledForPeriod = alreadySettledForPeriod;
            this.unsettledAdvances = unsettledAdvances;
        }
    }

    private static volatile boolean settlementsTableChecked = false;
    private static volatile boolean attendanceSettledColChecked = false;

    private final WorkerDAO workerDAO;
    private final DailyAttendanceDAO attendanceDAO;
    private final AdvanceAndPayrollDAO payrollDAO;

    public PayrollService() {
        this.workerDAO = new WorkerDAO();
        this.attendanceDAO = new DailyAttendanceDAO();
        this.payrollDAO = new AdvanceAndPayrollDAO();
    }

    private void ensureSettlementsTableExists(Connection conn) throws SQLException {
        if (settlementsTableChecked) {
            return;
        }
        synchronized (PayrollService.class) {
            if (settlementsTableChecked) {
                return;
            }
            String sql = "CREATE TABLE IF NOT EXISTS payroll_settlements (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "worker_id INTEGER NOT NULL," +
                    "start_date TEXT NOT NULL," +
                    "end_date TEXT NOT NULL," +
                    "settled_date TEXT NOT NULL," +
                    "settled_shifts_count INTEGER DEFAULT 0," +
                    "net_paid REAL DEFAULT 0," +
                    "carryover_advance REAL DEFAULT 0" +
                    ")";
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(sql);
            }
            settlementsTableChecked = true;
        }
    }

    private void ensureAttendanceSettledColumnExists(Connection conn) throws SQLException {
        if (attendanceSettledColChecked) {
            return;
        }
        synchronized (PayrollService.class) {
            if (attendanceSettledColChecked) {
                return;
            }
            boolean hasCol = false;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA table_info(daily_attendance)")) {
                while (rs.next()) {
                    if ("is_settled".equalsIgnoreCase(rs.getString("name"))) {
                        hasCol = true;
                        break;
                    }
                }
            }
            if (!hasCol) {
                try (Statement alter = conn.createStatement()) {
                    alter.execute("ALTER TABLE daily_attendance ADD COLUMN is_settled INTEGER DEFAULT 0");
                }
            }
            attendanceSettledColChecked = true;
        }
    }

    private Set<Integer> getSettledAttendanceIds(Connection conn, int workerId, LocalDate startDate, LocalDate endDate) throws SQLException {
        ensureAttendanceSettledColumnExists(conn);
        ensureSettlementsTableExists(conn);

        Set<Integer> settledIds = new HashSet<>();
        String sql = "SELECT id, work_date FROM daily_attendance WHERE worker_id = ? AND work_date BETWEEN ? AND ? AND COALESCE(is_settled, 0) = 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, workerId);
            stmt.setString(2, startDate.toString());
            stmt.setString(3, endDate.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    settledIds.add(rs.getInt("id"));
                }
            }
        }
        return settledIds;
    }

    private void markAttendanceRowsSettled(Connection conn, int workerId, LocalDate startDate, LocalDate endDate) throws SQLException {
        ensureAttendanceSettledColumnExists(conn);
        String sql = "UPDATE daily_attendance SET is_settled = 1 " +
                "WHERE worker_id = ? AND work_date BETWEEN ? AND ? " +
                "AND UPPER(TRIM(status)) IN ('PRESENT', 'LATE') " +
                "AND COALESCE(is_settled, 0) = 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, workerId);
            stmt.setString(2, startDate.toString());
            stmt.setString(3, endDate.toString());
            stmt.executeUpdate();
        }
    }

    public List<SettledPeriodRecord> getSettledPeriodsByWorker(int workerId) throws SQLException {
        String sql = "SELECT * FROM payroll_settlements WHERE worker_id = ? ORDER BY settled_date DESC, id DESC";
        List<SettledPeriodRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementsTableExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, workerId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(new SettledPeriodRecord(
                                rs.getInt("id"),
                                rs.getInt("worker_id"),
                                LocalDate.parse(rs.getString("start_date")),
                                LocalDate.parse(rs.getString("end_date")),
                                LocalDate.parse(rs.getString("settled_date")),
                                rs.getInt("settled_shifts_count"),
                                rs.getDouble("net_paid"),
                                rs.getDouble("carryover_advance")
                        ));
                    }
                }
            }
        }
        return list;
    }

    public List<SettledPeriodRecord> getAllSettledPeriods() throws SQLException {
        String sql = "SELECT * FROM payroll_settlements ORDER BY settled_date DESC, id DESC";
        List<SettledPeriodRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementsTableExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new SettledPeriodRecord(
                            rs.getInt("id"),
                            rs.getInt("worker_id"),
                            LocalDate.parse(rs.getString("start_date")),
                            LocalDate.parse(rs.getString("end_date")),
                            LocalDate.parse(rs.getString("settled_date")),
                            rs.getInt("settled_shifts_count"),
                            rs.getDouble("net_paid"),
                            rs.getDouble("carryover_advance")
                    ));
                }
            }
        }
        return list;
    }

    public boolean addEntry(AdvanceAndPayroll entry) throws SQLException {
        if (entry == null || entry.getWorkerId() <= 0 || entry.getAmount() < 0) {
            throw new IllegalArgumentException("Invalid payroll or advance entry.");
        }
        if (entry.getEntryDate() == null) {
            entry.setEntryDate(LocalDate.now());
        }
        return payrollDAO.insert(entry);
    }

    public List<AdvanceAndPayroll> getEntriesByWorker(int workerId) throws SQLException {
        return payrollDAO.getByWorkerId(workerId);
    }

    public PayrollBreakdown calculateBreakdown(int workerId, LocalDate startDate, LocalDate endDate) throws SQLException {
        Worker worker = workerDAO.getById(workerId);
        if (worker == null) {
            throw new IllegalArgumentException("Worker not found with ID: " + workerId);
        }

        Set<Integer> settledAttendanceIds;
        try (Connection conn = DatabaseConnection.getConnection()) {
            settledAttendanceIds = getSettledAttendanceIds(conn, workerId, startDate, endDate);
        }

        double dailyWage = worker.getDailyWage();
        double hourlyRate = dailyWage / 8.0;
        double overtimeRate = hourlyRate * 1.5;

        double earnedFromDays = 0.0;
        double earnedFromOvertime = 0.0;
        int unsettledShiftsCount = 0;
        int settledShiftsCount = 0;

        List<DailyAttendance> attendanceList = attendanceDAO.getByWorkerId(workerId);
        for (DailyAttendance att : attendanceList) {
            LocalDate d = att.getAttendanceDate();
            if (d == null || d.isBefore(startDate) || d.isAfter(endDate)) {
                continue;
            }
            String status = att.getStatus() != null ? att.getStatus().toUpperCase() : "";
            if (!"PRESENT".equals(status) && !"LATE".equals(status)) {
                continue;
            }

            if (settledAttendanceIds.contains(att.getId())) {
                settledShiftsCount++;
                continue;
            }

            unsettledShiftsCount++;
            if ("PRESENT".equals(status)) {
                earnedFromDays += dailyWage;
            } else {
                earnedFromDays += dailyWage * 0.75;
            }
            earnedFromOvertime += Math.max(0.0, att.getOvertimeHours()) * overtimeRate;
        }

        double bonuses = 0.0;
        double openAdvances = 0.0;
        List<AdvanceAndPayroll> unsettled = new ArrayList<>();

        List<AdvanceAndPayroll> entries = payrollDAO.getByWorkerId(workerId);
        for (AdvanceAndPayroll entry : entries) {
            if (entry.isSettled()) {
                continue;
            }
            LocalDate d = entry.getEntryDate();
            if (d != null && d.isAfter(endDate)) {
                continue;
            }
            String type = entry.getEntryType() != null ? entry.getEntryType().toUpperCase() : "ADVANCE";
            if ("BONUS".equals(type) && (d == null || !d.isBefore(startDate))) {
                bonuses += entry.getAmount();
            } else if ("ADVANCE".equals(type) || "DEDUCTION".equals(type)) {
                openAdvances += Math.max(0.0, entry.getAmount());
                unsettled.add(entry);
            }
        }

        unsettled.sort(Comparator.comparing(
                a -> a.getEntryDate() != null ? a.getEntryDate() : LocalDate.MIN
        ));

        boolean hasAnyShiftsInPeriod = (settledShiftsCount + unsettledShiftsCount) > 0;
        boolean alreadySettledForPeriod = hasAnyShiftsInPeriod && unsettledShiftsCount == 0;
        double grossPay = alreadySettledForPeriod ? 0.0 : (earnedFromDays + earnedFromOvertime + bonuses);
        double netPay = alreadySettledForPeriod ? 0.0 : Math.max(0.0, grossPay - openAdvances);
        double remainingAdvance = alreadySettledForPeriod ? openAdvances : Math.max(0.0, openAdvances - grossPay);

        return new PayrollBreakdown(
                grossPay,
                openAdvances,
                netPay,
                remainingAdvance,
                unsettledShiftsCount,
                settledShiftsCount,
                alreadySettledForPeriod,
                unsettled
        );
    }

    public double calculateNetPay(int workerId, LocalDate startDate, LocalDate endDate) throws SQLException {
        return calculateBreakdown(workerId, startDate, endDate).netPay;
    }

    public PayrollBreakdown settlePayrollForPeriod(int workerId,
                                                   LocalDate startDate,
                                                   LocalDate endDate,
                                                   LocalDate settlementDate) throws SQLException {
        PayrollBreakdown breakdown = calculateBreakdown(workerId, startDate, endDate);
        if (breakdown.alreadySettledForPeriod) {
            throw new IllegalStateException("تم تصفية وصرف مرتب هذه الفترة مسبقاً.");
        }
        if (breakdown.unsettledShiftsCount == 0 && breakdown.grossPay <= 0.0) {
            throw new IllegalStateException("لا توجد أيام/ورديات غير مصفّاة في هذه الفترة.");
        }

        LocalDate effectiveDate = settlementDate != null ? settlementDate : LocalDate.now();
        double availableToDeduct = breakdown.grossPay;

        for (AdvanceAndPayroll adv : breakdown.unsettledAdvances) {
            double advAmount = Math.max(0.0, adv.getAmount());
            if (advAmount <= 0) {
                payrollDAO.markSettled(adv.getId(), effectiveDate, breakdown.netPay);
                continue;
            }
            if (availableToDeduct >= advAmount) {
                availableToDeduct -= advAmount;
                payrollDAO.markSettled(adv.getId(), effectiveDate, breakdown.netPay);
            } else {
                double leftover = advAmount - availableToDeduct;
                availableToDeduct = 0.0;
                payrollDAO.markSettled(adv.getId(), effectiveDate, breakdown.netPay);
                if (leftover > 0.0) {
                    AdvanceAndPayroll carryover = new AdvanceAndPayroll();
                    carryover.setWorkerId(workerId);
                    carryover.setEntryType("ADVANCE");
                    carryover.setAmount(leftover);
                    carryover.setEntryDate(effectiveDate);
                    carryover.setSettled(false);
                    payrollDAO.insert(carryover);
                }
            }
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementsTableExists(conn);
            markAttendanceRowsSettled(conn, workerId, startDate, endDate);

            String insertSettlementSql = "INSERT INTO payroll_settlements " +
                    "(worker_id, start_date, end_date, settled_date, settled_shifts_count, net_paid, carryover_advance) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(insertSettlementSql)) {
                stmt.setInt(1, workerId);
                stmt.setString(2, startDate.toString());
                stmt.setString(3, endDate.toString());
                stmt.setString(4, effectiveDate.toString());
                stmt.setInt(5, breakdown.unsettledShiftsCount);
                stmt.setDouble(6, breakdown.netPay);
                stmt.setDouble(7, breakdown.remainingAdvance);
                stmt.executeUpdate();
            }
        }

        return calculateBreakdown(workerId, startDate, endDate);
    }
}