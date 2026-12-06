package com.botanix.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite JDBC connections and writable application data directory resolution.
 */
public class DatabaseManager {
    private final Path databasePath;
    private final String jdbcUrl;

    public DatabaseManager() {
        this(resolveDefaultDatabasePath());
    }

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath;
        ensureParentDirectory(databasePath);
        this.jdbcUrl = "jdbc:sqlite:" + databasePath.toAbsolutePath();
    }

    public static Path resolveDefaultAppDataDir() {
        String customDir = System.getProperty("botanix.data.dir");
        if (customDir != null && !customDir.isBlank()) {
            return Paths.get(customDir.trim());
        }
        String userHome = System.getProperty("user.home", ".");
        return Paths.get(userHome, ".botanix-ar");
    }

    public static Path resolveDefaultDatabasePath() {
        String customDb = System.getProperty("botanix.db.path");
        if (customDb != null && !customDb.isBlank()) {
            return Paths.get(customDb.trim());
        }
        return resolveDefaultAppDataDir().resolve("botanix.db");
    }

    private void ensureParentDirectory(Path path) {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null && !Files.exists(parent)) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to create database directory: " + parent, e);
            }
        }
    }

    public Connection openConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public boolean verifyConnection() {
        try (Connection conn = openConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
