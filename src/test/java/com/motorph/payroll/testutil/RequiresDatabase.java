package com.motorph.payroll.testutil;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.*;

/**
 * Marks a test (or test class) that requires a reachable, seeded MySQL
 * database. Tests carrying this annotation are skipped automatically when
 * no database is reachable, and tagged {@code integration} so they can be
 * included or excluded by Maven profile.
 *
 * Unit tests must NOT carry this annotation: a unit test exercises logic
 * in isolation. Anything that goes through a DAO or service that touches
 * MySQLDatabaseConnection is an integration test.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Tag("integration")
@ExtendWith(DatabaseAvailabilityCondition.class)
public @interface RequiresDatabase {
}
