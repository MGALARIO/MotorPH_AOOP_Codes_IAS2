package com.motorph.payroll.database;

import java.sql.Connection;

/**
 * Connection-provider boundary for the payroll system's database.
 *
 * <p>Deliberately small: it only supplies connections. Domain queries
 * live in the DAO interfaces ({@code PayslipDAO}, {@code PayrollDAO},
 * {@code AttendanceDAO}, {@code EmployeeDAO}, ...) which receive an
 * {@code IDatabaseConnection} and own their SQL. Schema-evolution DDL
 * lives in {@link SchemaMigrator}.
 */
public interface IDatabaseConnection {

    /** Returns a reusable shared connection (lazily reopened if closed). */
    Connection getConnection() throws Exception;

    /** Creates a fresh connection for isolated operations. */
    Connection getNewConnection();

    /** Closes the shared connection. */
    void closeConnection();
}
