package com.msms.dao;

import com.msms.config.DatabaseConnection;
import com.msms.model.TransportRoute;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TransportRouteDAO {

    private static volatile boolean passengerColumnChecked = false;

    private void ensurePassengerColumnExists(Connection conn) throws SQLException {
        if (passengerColumnChecked) {
            return;
        }
        synchronized (TransportRouteDAO.class) {
            if (passengerColumnChecked) {
                return;
            }
            boolean hasPassengerCount = false;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA table_info(transport_routes)")) {
                while (rs.next()) {
                    if ("passengers_count".equalsIgnoreCase(rs.getString("name"))) {
                        hasPassengerCount = true;
                        break;
                    }
                }
            }
            if (!hasPassengerCount) {
                try (Statement alter = conn.createStatement()) {
                    alter.execute("ALTER TABLE transport_routes ADD COLUMN passengers_count INTEGER DEFAULT 1");
                }
            }
            passengerColumnChecked = true;
        }
    }

    public boolean insert(TransportRoute route) throws SQLException {
        String sql = "INSERT INTO transport_routes (route_name, driver_name, phone, vehicle_cost_per_trip, passengers_count) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensurePassengerColumnExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, route.getRouteName());
                stmt.setString(2, route.getDriverName());
                stmt.setString(3, route.getPickupPoint());
                stmt.setDouble(4, Math.max(0.0, route.getDailyCost()));
                stmt.setInt(5, Math.max(0, route.getPassengerCount()));
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean update(TransportRoute route) throws SQLException {
        String sql = "UPDATE transport_routes SET route_name = ?, driver_name = ?, phone = ?, vehicle_cost_per_trip = ?, passengers_count = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensurePassengerColumnExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, route.getRouteName());
                stmt.setString(2, route.getDriverName());
                stmt.setString(3, route.getPickupPoint());
                stmt.setDouble(4, Math.max(0.0, route.getDailyCost()));
                stmt.setInt(5, Math.max(0, route.getPassengerCount()));
                stmt.setInt(6, route.getId());
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM transport_routes WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public TransportRoute getById(int id) throws SQLException {
        String sql = "SELECT * FROM transport_routes WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensurePassengerColumnExists(conn);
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

    public List<TransportRoute> getAll() throws SQLException {
        String sql = "SELECT * FROM transport_routes ORDER BY id DESC";
        List<TransportRoute> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensurePassengerColumnExists(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<TransportRoute> getActiveRoutes() throws SQLException {
        return getAll().stream()
                .filter(TransportRoute::isActive)
                .toList();
    }

    public double getTotalDailyCost() throws SQLException {
        double total = 0.0;
        for (TransportRoute route : getAll()) {
            if (route.isActive()) {
                total += Math.max(0.0, route.getDailyCost());
            }
        }
        return total;
    }

    private TransportRoute mapRow(ResultSet rs) throws SQLException {
        TransportRoute r = new TransportRoute();
        r.setId(rs.getInt("id"));
        r.setRouteName(rs.getString("route_name"));
        r.setDriverName(rs.getString("driver_name"));
        r.setPickupPoint(rs.getString("phone"));
        r.setDailyCost(rs.getDouble("vehicle_cost_per_trip"));
        try {
            int pCount = rs.getInt("passengers_count");
            r.setPassengerCount(pCount > 0 ? pCount : 1);
        } catch (SQLException ignored) {
            r.setPassengerCount(1);
        }
        r.setActive(true);
        return r;
    }
}