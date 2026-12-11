package com.msms.dao;

import com.msms.config.DatabaseConnection;
import com.msms.model.AdvanceAndPayroll;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AdvanceAndPayrollDAO {

    private static volatile boolean settlementColumnsChecked = false;

    private void ensureSettlementColumnsExists(Connection conn) throws SQLException {
        if (settlementColumnsChecked) {
            return;
        }
        synchronized (AdvanceAndPayrollDAO.class) {
            if (settlementColumnsChecked) {
                return;
            }
            boolean hasIsSettled = false;
            boolean hasSettledDate = false;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA table_info(advances_and_payroll)")) {
                while (rs.next()) {
                    String col = rs.getString("name");
                    if ("is_settled".equalsIgnoreCase(col)) {
                        hasIsSettled = true;
                    } else if ("settled_date".equalsIgnoreCase(col)) {
                        hasSettledDate = true;
                    }
                }
            }
            try (Statement alterStmt = conn.createStatement()) {
                if (!hasIsSettled) {
                    alterStmt.execute("ALTER TABLE advances_and_payroll ADD COLUMN is_settled INTEGER DEFAULT 0");
                }
                if (!hasSettledDate) {
                    alterStmt.execute("ALTER TABLE advances_and_payroll ADD COLUMN settled_date TEXT");
                }
            }
            settlementColumnsChecked = true;
        }
    }

    public boolean insert(AdvanceAndPayroll entry) throws SQLException {
        String sql = "INSERT INTO advances_and_payroll (worker_id, advance_amount, deduction_date, net_salary, is_settled, settled_date) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, entry.getWorkerId());
                stmt.setDouble(2, entry.getAmount());
                stmt.setString(3, entry.getEntryDate().toString());
                stmt.setDouble(4, 0.0);
                stmt.setInt(5, entry.isSettled() ? 1 : 0);
                stmt.setString(6, entry.getSettledDate() != null ? entry.getSettledDate().toString() : null);
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean update(AdvanceAndPayroll entry) throws SQLException {
        String sql = "UPDATE advances_and_payroll SET worker_id = ?, advance_amount = ?, deduction_date = ?, is_settled = ?, settled_date = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, entry.getWorkerId());
                stmt.setDouble(2, entry.getAmount());
                stmt.setString(3, entry.getEntryDate().toString());
                stmt.setInt(4, entry.isSettled() ? 1 : 0);
                stmt.setString(5, entry.getSettledDate() != null ? entry.getSettledDate().toString() : null);
                stmt.setInt(6, entry.getId());
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean markSettled(int id, LocalDate settledDate, double paidNetSalary) throws SQLException {
        String sql = "UPDATE advances_and_payroll SET is_settled = 1, settled_date = ?, net_salary = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, (settledDate != null ? settledDate : LocalDate.now()).toString());
                stmt.setDouble(2, paidNetSalary);
                stmt.setInt(3, id);
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean updateRemainingAdvance(int id, double remainingAmount) throws SQLException {
        String sql = "UPDATE advances_and_payroll SET advance_amount = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setDouble(1, Math.max(0.0, remainingAmount));
                stmt.setInt(2, id);
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM advances_and_payroll WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public AdvanceAndPayroll getById(int id) throws SQLException {
        String sql = "SELECT * FROM advances_and_payroll WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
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

    public List<AdvanceAndPayroll> getAll() throws SQLException {
        String sql = "SELECT * FROM advances_and_payroll ORDER BY deduction_date DESC, id DESC";
        List<AdvanceAndPayroll> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<AdvanceAndPayroll> getByWorkerId(int workerId) throws SQLException {
        String sql = "SELECT * FROM advances_and_payroll WHERE worker_id = ? ORDER BY deduction_date DESC";
        List<AdvanceAndPayroll> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureSettlementColumnsExists(conn);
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

    private AdvanceAndPayroll mapRow(ResultSet rs) throws SQLException {
        AdvanceAndPayroll p = new AdvanceAndPayroll();
        p.setId(rs.getInt("id"));
        p.setWorkerId(rs.getInt("worker_id"));
        p.setEntryType("ADVANCE");
        p.setAmount(rs.getDouble("advance_amount"));
        String dateStr = rs.getString("deduction_date");
        if (dateStr != null && !dateStr.isBlank()) {
            p.setEntryDate(LocalDate.parse(dateStr));
        }
        try {
            p.setSettled(rs.getInt("is_settled") == 1);
            String settledStr = rs.getString("settled_date");
            if (settledStr != null && !settledStr.isBlank()) {
                p.setSettledDate(LocalDate.parse(settledStr));
            }
        } catch (SQLException ignored) {
            p.setSettled(false);
        }
        return p;
    }
}