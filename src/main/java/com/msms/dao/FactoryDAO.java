package com.msms.dao;

import com.msms.config.DatabaseConnection;
import com.msms.model.Factory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FactoryDAO {

    public boolean insert(Factory factory) throws SQLException {
        String sql = "INSERT INTO factories (factory_name, contact_person, phone, location, supply_rate) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, factory.getName());
            stmt.setString(2, "");
            stmt.setString(3, factory.getContactPhone());
            stmt.setString(4, factory.getLocation());
            stmt.setDouble(5, factory.getDailyBillingRate());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean update(Factory factory) throws SQLException {
        String sql = "UPDATE factories SET factory_name = ?, phone = ?, location = ?, supply_rate = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, factory.getName());
            stmt.setString(2, factory.getContactPhone());
            stmt.setString(3, factory.getLocation());
            stmt.setDouble(4, factory.getDailyBillingRate());
            stmt.setInt(5, factory.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM factories WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public Factory getById(int id) throws SQLException {
        String sql = "SELECT * FROM factories WHERE id = ?";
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

    public List<Factory> getAll() throws SQLException {
        String sql = "SELECT * FROM factories ORDER BY id DESC";
        List<Factory> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Factory mapRow(ResultSet rs) throws SQLException {
        Factory f = new Factory();
        f.setId(rs.getInt("id"));
        f.setName(rs.getString("factory_name"));
        f.setLocation(rs.getString("location"));
        f.setContactPhone(rs.getString("phone"));
        f.setDailyBillingRate(rs.getDouble("supply_rate"));
        f.setActive(true);
        return f;
    }
}