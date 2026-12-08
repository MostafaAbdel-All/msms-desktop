package com.msms.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DatabaseConnection {

    private static final String DB_PATH = "database/msms.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_PATH;

    public static Connection getConnection() throws SQLException {
        System.out.println("[DB] Using database at: " + Paths.get(DB_PATH).toAbsolutePath());
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static void initializeDatabase() {
        try {
            Path schemaPath = Paths.get("database/schema.sql");
            if (Files.exists(schemaPath)) {
                String sql = Files.readString(schemaPath);
                try (Connection conn = getConnection();
                        Statement stmt = conn.createStatement()) {
                    for (String statement : sql.split(";")) {
                        String trimmed = statement.trim();
                        if (!trimmed.isEmpty()) {
                            stmt.execute(trimmed);
                        }
                    }
                }
            }
        } catch (IOException | SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
        }
    }

    public static boolean backupDatabase() {
        try {
            Path source = Paths.get(DB_PATH);
            if (!Files.exists(source)) {
                return false;
            }
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path backupDir = Paths.get("backups");
            Files.createDirectories(backupDir);
            Path target = backupDir.resolve("msms_backup_" + timestamp + ".db");
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.err.println("Backup failed: " + e.getMessage());
            return false;
        }
    }
}