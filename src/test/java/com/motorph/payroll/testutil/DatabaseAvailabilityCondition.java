package com.motorph.payroll.testutil;

import com.motorph.payroll.database.MySQLDatabaseConnection;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.sql.Connection;

/**
 * JUnit 5 execution condition behind {@link RequiresDatabase}.
 *
 * Probes the configured MySQL database once per test JVM and caches the
 * result. When the database is unreachable, annotated tests are disabled
 * (reported as skipped) instead of failing with connection errors, so
 * {@code mvn clean verify} stays green on machines without a seeded DB.
 */
public class DatabaseAvailabilityCondition implements ExecutionCondition {

    private static final ConditionEvaluationResult ENABLED =
            ConditionEvaluationResult.enabled("MySQL database is reachable");

    private static final ConditionEvaluationResult DISABLED =
            ConditionEvaluationResult.disabled(
                "Skipped: MySQL database not reachable (integration test requires a seeded DB)");

    private static volatile Boolean available;

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        return isDatabaseAvailable() ? ENABLED : DISABLED;
    }

    static boolean isDatabaseAvailable() {
        if (available == null) {
            synchronized (DatabaseAvailabilityCondition.class) {
                if (available == null) {
                    available = probe();
                }
            }
        }
        return available;
    }

    private static boolean probe() {
        try (Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            return conn != null && conn.isValid(2);
        } catch (Throwable t) {
            return false;
        }
    }
}
