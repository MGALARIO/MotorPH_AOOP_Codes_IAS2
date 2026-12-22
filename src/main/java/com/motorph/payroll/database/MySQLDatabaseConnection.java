package com.motorph.payroll.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * MySQL implementation of {@link IDatabaseConnection}.
 *
 * <p>Pure connection provider: supplies a shared singleton connection as
 * well as isolated per-operation connections. All domain queries that
 * previously lived here were moved to the DAO layer
 * ({@code PayslipDAOImpl}, {@code PayrollDAOImpl}, {@code AttendanceDAOImpl},
 * {@code EmployeeDAOImpl}); schema DDL moved to {@link SchemaMigrator}.
 */
public class MySQLDatabaseConnection implements IDatabaseConnection {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MySQLDatabaseConnection.class);

    private static final String DB_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;

    static {
        java.util.Properties props = new java.util.Properties();
        try (java.io.InputStream in = MySQLDatabaseConnection.class
                .getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) props.load(in);
            else log.error("[DB] db.properties not found on classpath. Copy db.properties.example to db.properties.");
        } catch (java.io.IOException e) {
            log.error("[DB] Failed to load db.properties: " + e.getMessage());
        }
        DB_URL      = props.getProperty("db.url",      "jdbc:mysql://localhost:3306/payrollsystem_db");
        DB_USER     = props.getProperty("db.user",     "root");
        DB_PASSWORD = props.getProperty("db.password", "");
    }

    private Connection connection;

    private MySQLDatabaseConnection() {}

    // Singleton for static facade usage
    private static MySQLDatabaseConnection instance;

    public static synchronized MySQLDatabaseConnection getInstance() {
        if (instance == null) {
            instance = new MySQLDatabaseConnection();
            // Create report stored procedures on first instance creation
            new SchemaMigrator(instance).createReportStoredProcedures();
        }
        return instance;
    }

    // Connection Management

    @Override
    @edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
        value = "EI_EXPOSE_REP",
        justification = "Shared singleton connection is intentional; callers may close it and it is lazily reopened")
    public Connection getConnection() throws Exception {
        if (connection == null || connection.isClosed()) {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        }
        return connection;
    }

    /**
     * Obtain a separate database connection for isolated operations.
     *
     * This method is useful when you need to perform database operations
     * that should not interfere with the main application connection.
     */
    @Override
    public Connection getNewConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException e) {
            log.error("[DB] JDBC driver not found: " + e.getMessage());
            return null;
        } catch (SQLException e) {
            log.error("[DB] Connection failed (" + e.getErrorCode() + "): " + e.getMessage());
            return null;
        }
    }

    @Override
    public void closeConnection() {
        try {
            if (connection != null) connection.close();
        } catch (SQLException ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
    }
}
