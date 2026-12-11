package com.msms.dao;

import com.msms.config.DatabaseConnection;
import com.msms.model.DailyAttendance;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DailyAttendanceDAO {

    private static final double STANDARD_SHIFT_HOURS = 8.0;
    private static final String DEFAULT_SHIFT_NAME = "الوردية الأولى";
    private static volatile boolean columnsChecked = false;

    private void ensureColumnsExist(Connection conn) throws SQLException {
        if (columnsChecked) {
            return;
        }
        synchronized (DailyAttendanceDAO.class) {
            if (columnsChecked) {
                return;
            }
            boolean hasShiftColumn = false;
            boolean hasUsedTransportColumn = false;
            boolean hasTransportRouteColumn = false;
            try (Statement checkStmt = conn.createStatement();
                 ResultSet rs = checkStmt.executeQuery("PRAGMA table_info(daily_attendance)")) {
                while (rs.next()) {
                    String colName = rs.getString("name");
                    if ("shift_name".equalsIgnoreCase(colName)) {
                        hasShiftColumn = true;
                    } else if ("used_transport".equalsIgnoreCase(colName)) {
                        hasUsedTransportColumn = true;
                    } else if ("transport_route_id".equalsIgnoreCase(colName)) {
                        hasTransportRouteColumn = true;
                    }
                }
            }
            try (Statement alterStmt = conn.createStatement()) {
                if (!hasShiftColumn) {
                    alterStmt.execute("ALTER TABLE daily_attendance ADD COLUMN shift_name TEXT DEFAULT 'الوردية الأولى'");
                }
                if (!hasUsedTransportColumn) {
                    alterStmt.execute("ALTER TABLE daily_attendance ADD COLUMN used_transport INTEGER DEFAULT 1");
                }
                if (!hasTransportRouteColumn) {
                    alterStmt.execute("ALTER TABLE daily_attendance ADD COLUMN transport_route_id INTEGER DEFAULT 0");
                }
            }
            columnsChecked = true;
        }
    }

    private String normalizeShift(String shiftName) {
        if (shiftName == null || shiftName.isBlank()) {
            return DEFAULT_SHIFT_NAME;
        }
        return shiftName.trim();
    }

    private double calculateTotalHours(DailyAttendance attendance) {
        String status = attendance.getStatus() != null ? attendance.getStatus().trim().toUpperCase() : "PRESENT";
        if ("ABSENT".equals(status) || "LEAVE".equals(status)) {
            return 0.0;
        }
        double overtime = Math.max(0.0, attendance.getOvertimeHours());
        return STANDARD_SHIFT_HOURS + overtime;
    }

    public boolean insert(DailyAttendance attendance) throws SQLException {
        String sql = "INSERT INTO daily_attendance (worker_id, factory_id, work_date, shift_name, hours_worked, status, used_transport, transport_route_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, attendance.getWorkerId());
                stmt.setInt(2, attendance.getFactoryId());
                stmt.setString(3, attendance.getAttendanceDate().toString());
                stmt.setString(4, normalizeShift(attendance.getShiftName()));
                stmt.setDouble(5, calculateTotalHours(attendance));
                stmt.setString(6, attendance.getStatus());
                stmt.setInt(7, attendance.isUsedTransport() ? 1 : 0);
                stmt.setInt(8, Math.max(0, attendance.getTransportRouteId()));
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean update(DailyAttendance attendance) throws SQLException {
        String sql = "UPDATE daily_attendance SET worker_id = ?, factory_id = ?, work_date = ?, shift_name = ?, hours_worked = ?, status = ?, used_transport = ?, transport_route_id = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, attendance.getWorkerId());
                stmt.setInt(2, attendance.getFactoryId());
                stmt.setString(3, attendance.getAttendanceDate().toString());
                stmt.setString(4, normalizeShift(attendance.getShiftName()));
                stmt.setDouble(5, calculateTotalHours(attendance));
                stmt.setString(6, attendance.getStatus());
                stmt.setInt(7, attendance.isUsedTransport() ? 1 : 0);
                stmt.setInt(8, Math.max(0, attendance.getTransportRouteId()));
                stmt.setInt(9, attendance.getId());
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean upsertByWorkerAndDate(DailyAttendance attendance) throws SQLException {
        String shift = normalizeShift(attendance.getShiftName());
        String selectSql = "SELECT id FROM daily_attendance WHERE worker_id = ? AND work_date = ? AND COALESCE(NULLIF(TRIM(shift_name), ''), 'الوردية الأولى') = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, attendance.getWorkerId());
                selectStmt.setString(2, attendance.getAttendanceDate().toString());
                selectStmt.setString(3, shift);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (rs.next()) {
                        attendance.setId(rs.getInt("id"));
                        return update(attendance);
                    }
                }
            }
        }
        return insert(attendance);
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM daily_attendance WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public DailyAttendance getById(int id) throws SQLException {
        String sql = "SELECT * FROM daily_attendance WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }
        }
        return null;
    }

    public List<DailyAttendance> getAll() throws SQLException {
        String sql = "SELECT * FROM daily_attendance ORDER BY work_date DESC, id DESC";
        List<DailyAttendance> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<DailyAttendance> getByDate(LocalDate date) throws SQLException {
        String sql = "SELECT * FROM daily_attendance WHERE work_date = ? ORDER BY id DESC";
        List<DailyAttendance> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, date.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        }
        return list;
    }

    public List<DailyAttendance> getByDateAndFactory(LocalDate date, int factoryId) throws SQLException {
        String sql = "SELECT * FROM daily_attendance WHERE work_date = ? AND factory_id = ? ORDER BY id DESC";
        List<DailyAttendance> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, date.toString());
                stmt.setInt(2, factoryId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        }
        return list;
    }

    public List<DailyAttendance> getByWorkerId(int workerId) throws SQLException {
        String sql = "SELECT * FROM daily_attendance WHERE worker_id = ? ORDER BY work_date DESC";
        List<DailyAttendance> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, workerId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        }
        return list;
    }

    public List<DailyAttendance> getByPeriod(LocalDate startDate, LocalDate endDate, Integer factoryId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM daily_attendance WHERE work_date BETWEEN ? AND ?");
        if (factoryId != null && factoryId > 0) {
            sql.append(" AND factory_id = ?");
        }
        sql.append(" ORDER BY work_date DESC, id DESC");

        List<DailyAttendance> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureColumnsExist(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
                stmt.setString(1, startDate.toString());
                stmt.setString(2, endDate.toString());
                if (factoryId != null && factoryId > 0) {
                    stmt.setInt(3, factoryId);
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        }
        return list;
    }

    private DailyAttendance mapRow(ResultSet rs) throws SQLException {
        DailyAttendance a = new DailyAttendance();
        a.setId(rs.getInt("id"));
        a.setWorkerId(rs.getInt("worker_id"));
        a.setFactoryId(rs.getInt("factory_id"));
        String dateStr = rs.getString("work_date");
        if (dateStr != null && !dateStr.isBlank()) {
            a.setAttendanceDate(LocalDate.parse(dateStr));
        }
        try {
            a.setShiftName(rs.getString("shift_name"));
        } catch (SQLException ignored) {
            a.setShiftName(DEFAULT_SHIFT_NAME);
        }
        double hoursWorked = rs.getDouble("hours_worked");
        a.setOvertimeHours(Math.max(0.0, hoursWorked - STANDARD_SHIFT_HOURS));
        a.setStatus(rs.getString("status"));
        try {
            a.setUsedTransport(rs.getInt("used_transport") != 0);
        } catch (SQLException ignored) {
            a.setUsedTransport(true);
        }
        try {
            a.setTransportRouteId(Math.max(0, rs.getInt("transport_route_id")));
        } catch (SQLException ignored) {
            a.setTransportRouteId(0);
        }
        return a;
    }
}