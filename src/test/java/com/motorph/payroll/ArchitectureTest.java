package com.motorph.payroll;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Layering rules (release gate 22).
 *
 * The javafx UI layer must not access java.sql directly; all persistence
 * goes through the service/DAO layers. This rule was enabled after the
 * BaseDashboard JDBC purge (ARC-01) and now prevents regressions.
 */
class ArchitectureTest {

    private static final JavaClasses CLASSES =
            new ClassFileImporter().importPackages("com.motorph.payroll");

    private static final ArchRule UI_MUST_NOT_ACCESS_JDBC = noClasses()
            .that().resideInAPackage("..javafx..")
            .should().accessClassesThat().resideInAPackage("java.sql")
            .as("UI (javafx) classes must not use JDBC directly; go through the service/DAO layer");

    private static final ArchRule DAO_MUST_NOT_ACCESS_UI = noClasses()
            .that().resideInAPackage("..dao..")
            .should().accessClassesThat().resideInAPackage("..javafx..")
            .as("DAO layer must not depend on the UI layer");

    @Test
    void uiLayerDoesNotUseJdbc() {
        UI_MUST_NOT_ACCESS_JDBC.check(CLASSES);
    }

    @Test
    void daoLayerDoesNotDependOnUi() {
        DAO_MUST_NOT_ACCESS_UI.check(CLASSES);
    }
}
