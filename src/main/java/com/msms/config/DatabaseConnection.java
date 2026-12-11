package com.msms.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
import java.util.List;

public class DatabaseConnection {

    private static final String RELATIVE_DB = "database/msms.db";
    private static final String RELATIVE_SCHEMA = "database/schema.sql";
    private static final String CLASSPATH_SCHEMA = "/database/schema.sql";

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("[DB] SQLite JDBC driver not found: " + e.getMessage());
        }
    }

    private static Path resolveDatabasePath() {
        List<Path> candidates = List.of(
                Paths.get(RELATIVE_DB),
                Paths.get("..", RELATIVE_DB),
                Paths.get("..", "..", RELATIVE_DB)
        );

        for (Path candidate : candidates) {
            Path normalized = candidate.toAbsolutePath().normalize();
            if (Files.exists(normalized)) {
                return normalized;
            }
        }

        return Paths.get(RELATIVE_DB).toAbsolutePath().normalize();
    }

    private static String loadSchemaSql() {
        List<Path> candidates = List.of(
                Paths.get(RELATIVE_SCHEMA),
                Paths.get("..", RELATIVE_SCHEMA),
                Paths.get("..", "..", RELATIVE_SCHEMA)
        );

        for (Path candidate : candidates) {
            Path normalized = candidate.toAbsolutePath().normalize();
            if (Files.exists(normalized)) {
                try {
                    return Files.readString(normalized, StandardCharsets.UTF_8);
                } catch (IOException e) {
                    System.err.println("[DB] Could not read external schema.sql: " + e.getMessage());
                }
            }
        }

        try (InputStream in = DatabaseConnection.class.getResourceAsStream(CLASSPATH_SCHEMA)) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            System.err.println("[DB] Could not read classpath schema.sql: " + e.getMessage());
        }

        return null;
    }

    public static Connection getConnection() throws SQLException {
        Path dbFile = resolveDatabasePath();
        try {
            if (dbFile.getParent() != null) {
                Files.createDirectories(dbFile.getParent());
            }
        } catch (IOException ignored) {
        }

        String jdbcUrl = "jdbc:sqlite:" + dbFile.toString().replace("\\", "/");
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA busy_timeout = 8000;");
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA journal_mode = WAL;");
            stmt.execute("PRAGMA synchronous = NORMAL;");
        }
        return conn;
    }

    public static void initializeDatabase() {
        try {
            String sql = loadSchemaSql();
            if (sql != null && !sql.isBlank()) {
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
        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
        }
    }

    public static boolean backupDatabase() {
        try {
            Path source = resolveDatabasePath();
            if (!Files.exists(source)) {
                return false;
            }
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path baseDir = source.getParent() != null && source.getParent().getParent() != null
                    ? source.getParent().getParent()
                    : Paths.get(".");
            Path backupDir = baseDir.resolve("backups");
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