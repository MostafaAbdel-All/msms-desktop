package com.msms.dao;

import com.msms.config.DatabaseConnection;
import com.msms.model.Worker;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WorkerDAO {

    public boolean insert(Worker worker) throws SQLException {
        String sql = "INSERT INTO workers (full_name, national_id, phone, job_title, daily_wage) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, worker.getFullName());
            stmt.setString(2, worker.getNationalId());
            stmt.setString(3, worker.getPhone());
            stmt.setString(4, worker.getRoleOrSpecialty());
            stmt.setDouble(5, worker.getDailyWage());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean update(Worker worker) throws SQLException {
        String sql = "UPDATE workers SET full_name = ?, national_id = ?, phone = ?, job_title = ?, daily_wage = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, worker.getFullName());
            stmt.setString(2, worker.getNationalId());
            stmt.setString(3, worker.getPhone());
            stmt.setString(4, worker.getRoleOrSpecialty());
            stmt.setDouble(5, worker.getDailyWage());
            stmt.setInt(6, worker.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM workers WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public Worker getById(int id) throws SQLException {
        String sql = "SELECT * FROM workers WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Worker> getAll() throws SQLException {
        String sql = "SELECT * FROM workers ORDER BY id DESC";
        List<Worker> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Worker mapRow(ResultSet rs) throws SQLException {
        Worker w = new Worker();
        w.setId(rs.getInt("id"));
        w.setFullName(rs.getString("full_name"));
        w.setNationalId(rs.getString("national_id"));
        w.setPhone(rs.getString("phone"));
        w.setRoleOrSpecialty(rs.getString("job_title"));
        w.setDailyWage(rs.getDouble("daily_wage"));
        w.setActive(true);
        return w;
    }
}