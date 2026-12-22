package com.motorph.payroll.util;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Owns the CSV export (write-only) file-access behavior that was previously
 * scattered across several button handlers in {@code BaseDashboard}
 * (leave report export, attendance report export, employee list export,
 * and payroll summary export).
 *
 * <p>This class is intentionally narrow: it is responsible only for
 * (1) prompting the user for a save location via a CSV-scoped
 * {@link FileChooser}, and (2) writing already-formatted CSV text to disk.
 * It does not know about Employee, Payslip, LeaveRequest, or any other
 * domain object, and it has no relationship to the database-backed
 * persistence layer ({@code IDatabaseConnection} / DAO classes) &mdash;
 * report-specific formatting (headers, column ordering, escaping of
 * special characters) is intentionally left at each call site, since that
 * formatting is presentation logic tied to a specific dashboard view, not
 * a persistence concern.
 *
 * <p>Introduced as part of Week 5 / Homework 5 (Preparing the Codebase for
 * Persistence Integration) to make CSV file access explicit and visible in
 * the code structure, per the MotorPH Milestone 1 Design Log decision that
 * the UI layer should remain persistence-agnostic. Existing behavior
 * (dialog titles, default file names, alert messages, and CSV content) is
 * preserved exactly as it was before this extraction.
 */
public final class CsvExportService {

    private CsvExportService() {
        // utility class; no instances
    }

    /**
     * Opens a "Save As" dialog scoped to CSV files.
     *
     * @param owner           the window that owns the dialog (may be {@code null})
     * @param dialogTitle     the dialog's title bar text
     * @param initialFileName the default file name offered to the user
     * @return the chosen {@link File}, or {@code null} if the user cancelled
     */
    public static File chooseSaveFile(Window owner, String dialogTitle, String initialFileName) {
        FileChooser fc = new FileChooser();
        fc.setTitle(dialogTitle);
        fc.setInitialFileName(initialFileName);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        return fc.showSaveDialog(owner);
    }

    /**
     * Writes already-formatted CSV text to {@code file} using UTF-8 encoding.
     * Callers are responsible for building the header row, formatting each
     * data row, and escaping any special characters before calling this
     * method &mdash; this method performs no formatting of its own.
     *
     * @param file           the destination file chosen via {@link #chooseSaveFile}
     * @param fullCsvContent the complete CSV text (header + rows) to write
     * @throws IOException if the file cannot be written
     */
    public static void writeCsvContent(File file, String fullCsvContent) throws IOException {
        Files.write(file.toPath(), fullCsvContent.getBytes(StandardCharsets.UTF_8));
    }
}
