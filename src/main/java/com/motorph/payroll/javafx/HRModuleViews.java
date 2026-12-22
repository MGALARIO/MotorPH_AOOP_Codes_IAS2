package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.time.LocalDate;
/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class HRModuleViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HRModuleViews.class);

    private final BaseDashboard d;

    HRModuleViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createHRModuleCard(String title, String description,
                                    AppIcons icon, Color accentColor,
                                    Runnable onAction) {
        return DashboardWidgetFactory.createHRModuleCard(title, description, icon, accentColor, onAction);
    }

    VBox createHRLeaveManagementView() {
        VBox container = new VBox(18);
        container.setPadding(new Insets(28, 36, 28, 36));
        container.setStyle("-fx-background-color: #f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Leave Management — All Employee Requests", "#008080");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateBackToDashboard());

        // Filter row
        javafx.scene.control.ComboBox<String> filterCombo = new javafx.scene.control.ComboBox<>();
        filterCombo.getItems().addAll("All", "Sent", "Received", "Approved", "Rejected", "Cancelled");
        filterCombo.setValue("All");
        filterCombo.setStyle("-fx-pref-width: 150;");
        Label filterLbl = new Label("Filter by status:");
        filterLbl.setFont(Font.font("Segoe UI", 13));
        HBox filterRow = new HBox(10, filterLbl, filterCombo);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> tbl = new TableView<>();
        tbl.setPrefHeight(400);
        tbl.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        // Remove blue focus ring and weird selection highlights
        tbl.setStyle("-fx-focus-color: transparent; -fx-faint-focus-color: transparent; -fx-border-color: #e2e8f0; -fx-border-radius: 6;");

        // {label, arrayIndex, prefWidth, minWidth}
        Object[][] cols = {
            {"Emp ID",      0,  68,  55},
            {"Employee",    1, 140, 100},
            {"Type",        2, 105,  85},
            {"Start",       3,  88,  80},
            {"End",         4,  88,  80},
            {"Days",        5,  45,  38},
            {"Reason",      6, 110,  70},
            {"Request",     7,  92,  80},
            {"Sub. Date",   8,  98,  92},
            {"Sub. Time",   9,  82,  78},
            {"Attachment", 10, 120, 100},
            {"Action Taken",11, 108,  92}
        };

        for (Object[] cd : cols) {
            final String label = (String) cd[0];
            final int    idx   = (int)    cd[1];
            final double pref  = (int)    cd[2];
            final double min   = (int)    cd[3];

            TableColumn<String[], String> col = new TableColumn<>(label);
            col.setPrefWidth(pref);
            col.setMinWidth(min);
            col.setResizable(true);
            col.setCellValueFactory(d ->
                new javafx.beans.property.SimpleStringProperty(
                    d.getValue().length > idx ? d.getValue()[idx] : ""));

            if ("Request".equals(label)) {
                col.setCellFactory(c2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        boolean cancelled = "Cancelled".equals(v);
                        setStyle(cancelled
                            ? "-fx-text-fill:#6b7280;-fx-font-weight:bold;-fx-alignment:CENTER;"
                            : "-fx-text-fill:#1d4ed8;-fx-font-weight:bold;-fx-alignment:CENTER;");
                    }
                });
            }

            if ("Action Taken".equals(label)) {
                col.setCellFactory(c2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        String fg;
                        switch (v) {
                            case "Approved":  fg = "#16a34a"; break;
                            case "Rejected":  fg = "#dc2626"; break;
                            case "Received":  fg = "#1d4ed8"; break;
                            case "Cancelled": fg = "#6b7280"; break;
                            default:          fg = "#b45309"; break; // Pending
                        }
                        setStyle("-fx-text-fill:" + fg + ";-fx-font-weight:bold;-fx-alignment:CENTER;");
                    }
                });
            }

            tbl.getColumns().add(col);
        }

        Runnable loadTable = () -> {
            tbl.getItems().clear();
            String filter = filterCombo.getValue();
            for (String[] raw : com.motorph.payroll.service.DashboardDataService.getAllLeaveRequests(filter)) {
                String status = raw[7];
                String requestNotif = "Cancelled".equals(status) ? "Cancelled" : "Received";
                String actionTaken;
                switch (status) {
                    case "Approved":  actionTaken = "Approved";  break;
                    case "Rejected":  actionTaken = "Rejected";  break;
                    case "Received":  actionTaken = "Received";  break;
                    case "Cancelled": actionTaken = "Cancelled"; break;
                    default:          actionTaken = "Pending";   break;
                }
                tbl.getItems().add(new String[]{
                    raw[0], raw[1], raw[2], raw[3], raw[4], raw[5], raw[6],
                    requestNotif, raw[8], raw[9], raw[10], actionTaken, status, raw[11]
                });
            }
        };
        loadTable.run();
        filterCombo.setOnAction(e -> loadTable.run());
        
        // Auto-refresh HR leave management table every 15 seconds
        javafx.animation.Timeline hrLeaveTableRefreshTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(15), event -> {
                loadTable.run();
            })
        );
        hrLeaveTableRefreshTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        hrLeaveTableRefreshTimer.play();

        String btnStyle = "-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:5;-fx-text-fill:white;-fx-min-width:140;";
        Button receiveBtn = new Button("✉ Mark Received");
        receiveBtn.setStyle("-fx-background-color:#3b82f6;" + btnStyle);
        receiveBtn.setDisable(true);
        Button approveBtn = new Button("✔ Approve");
        approveBtn.setStyle("-fx-background-color:#16a34a;" + btnStyle);
        approveBtn.setDisable(true);
        Button rejectBtn  = new Button("✖ Reject");
        rejectBtn.setStyle("-fx-background-color:#dc2626;" + btnStyle);
        rejectBtn.setDisable(true);

        tbl.getSelectionModel().getSelectedItems().addListener(
            (javafx.collections.ListChangeListener<String[]>) ch -> {
                boolean any = !tbl.getSelectionModel().getSelectedItems().isEmpty();
                receiveBtn.setDisable(!any);
                approveBtn.setDisable(!any);
                rejectBtn.setDisable(!any);
            });

        // Update status: request_id is at row[13], raw status at row[12]
        java.util.function.Consumer<String> updateStatus = newStatus -> {
            java.util.List<String[]> sel = new java.util.ArrayList<>(tbl.getSelectionModel().getSelectedItems());
            if (sel.isEmpty()) return;

            // Block action on cancelled requests
            java.util.List<String[]> cancelled = new java.util.ArrayList<>();
            java.util.List<String[]> actionable = new java.util.ArrayList<>();
            for (String[] row : sel) {
                if ("Cancelled".equals(row[12])) {
                    cancelled.add(row);
                } else {
                    actionable.add(row);
                }
            }
            if (!cancelled.isEmpty() && actionable.isEmpty()) {
                d.showAlert("Cannot Update", "The selected request(s) have been cancelled by the employee and cannot be modified. The employee must submit a new leave request.");
                return;
            }
            if (!cancelled.isEmpty()) {
                d.showAlert("Partial Update", cancelled.size() + " cancelled request(s) were skipped. Only active requests will be updated.");
            }

            if (!com.motorph.payroll.service.DashboardDataService.updateLeaveStatuses(
                    actionable, newStatus, d.currentUser.getFullName())) {
                d.showAlert("Error", "Update failed"); return;
            }
            loadTable.run();
            d.showAlert("Done", actionable.size() + " request(s) marked as " + newStatus + ".");
        };

        receiveBtn.setOnAction(e -> updateStatus.accept("Received"));
        approveBtn.setOnAction(e -> updateStatus.accept("Approved"));
        rejectBtn.setOnAction(e -> updateStatus.accept("Rejected"));

        // Export CSV button
        Button exportBtn = new Button("⬇ Export CSV");
        exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;" +
                           "-fx-padding:9 22;-fx-background-radius:5;-fx-min-width:130;");
        exportBtn.setOnAction(e -> {
            java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                d.stage, "Save Leave Report",
                "leave_report_" + java.time.LocalDate.now().toString().replace("-", "") + ".csv");
            if (file == null) return;
            try {
                StringBuilder csv = new StringBuilder();
                csv.append("Emp ID,Employee,Type,Start,End,Days,Reason,Request,Sub. Date,Sub. Time,Action Taken\n");
                for (String[] row : tbl.getItems()) {
                    for (int i = 0; i <= 10; i++) {   // cols 0-10 only (skip hidden 11,12)
                        String cell = row.length > i ? row[i] : "";
                        if (cell.contains(",") || cell.contains("\"") || cell.contains("\n"))
                            cell = "\"" + cell.replace("\"", "\"\"") + "\"";
                        csv.append(cell);
                        if (i < 10) csv.append(",");
                    }
                    csv.append("\n");
                }
                com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                d.showAlert("Export Successful", "Leave report saved to:\n" + file.getAbsolutePath() +
                          "\n\nRecords exported: " + tbl.getItems().size());
            } catch (Exception ex) {
                d.showAlert("Export Failed", "Could not save file: " + ex.getMessage());
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actionRow = new HBox(12, receiveBtn, approveBtn, rejectBtn, exportBtn, spacer);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        container.getChildren().addAll(header, filterRow, actionRow, tbl);
        return container;
    }

    VBox createHRAttendanceTrackingView() {
        VBox container = new VBox(18);
        container.setPadding(new Insets(18, 18, 18, 18));
        container.setStyle("-fx-background-color: #f5f5f5;");

        // Use standardized header
        HBox header = d.createStandardHeader("Back to Dashboard", "Time & Attendance Tracking", "#008080");
        
        // Set up back button action
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateBackToDashboard());

        // Summary Cards - Present, Absent, Late, On Leave
        HBox cardsRow = new HBox(15);
        cardsRow.setAlignment(Pos.CENTER_LEFT);
        
        // Present Card
        VBox presentCard = new VBox(8);
        presentCard.setStyle("-fx-background-color: #256b51; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        ImageView presentIcon = AppIcons.PEOPLE.toImageView(20);
        Label presentTitle = new Label("Present Today");
        presentTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        presentTitle.setStyle("-fx-text-fill: white;");
        Label presentCount = new Label("0");
        presentCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        presentCount.setStyle("-fx-text-fill: white;");
        presentCard.getChildren().addAll(presentIcon, presentTitle, presentCount);
        
        // Absent Card
        VBox absentCard = new VBox(8);
        absentCard.setStyle("-fx-background-color: #dc2626; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        ImageView absentIcon = AppIcons.CROSS.toImageView(20);
        Label absentTitle = new Label("Absent Today");
        absentTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        absentTitle.setStyle("-fx-text-fill: white;");
        Label absentCount = new Label("0");
        absentCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        absentCount.setStyle("-fx-text-fill: white;");
        absentCard.getChildren().addAll(absentIcon, absentTitle, absentCount);
        
        // Late Card
        VBox lateCard = new VBox(8);
        lateCard.setStyle("-fx-background-color: #f59e0b; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        Label lateIcon = new Label("⏰");
        lateIcon.setFont(Font.font("Arial", 20));
        lateIcon.setStyle("-fx-text-fill: white;");
        Label lateTitle = new Label("Late Today");
        lateTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        lateTitle.setStyle("-fx-text-fill: white;");
        Label lateCount = new Label("0");
        lateCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        lateCount.setStyle("-fx-text-fill: white;");
        lateCard.getChildren().addAll(lateIcon, lateTitle, lateCount);
        
        // On Leave Card
        VBox leaveCard = new VBox(8);
        leaveCard.setStyle("-fx-background-color: #6366f1; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        ImageView leaveIcon = AppIcons.CLIPBOARD.toImageView(20);
        Label leaveTitle = new Label("On Leave Today");
        leaveTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        leaveTitle.setStyle("-fx-text-fill: white;");
        Label leaveCount = new Label("0");
        leaveCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        leaveCount.setStyle("-fx-text-fill: white;");
        leaveCard.getChildren().addAll(leaveIcon, leaveTitle, leaveCount);
        
        for (javafx.scene.layout.VBox _c : new javafx.scene.layout.VBox[]{presentCard, absentCard, lateCard, leaveCard}) {
            _c.setCursor(javafx.scene.Cursor.HAND);
        }
        javafx.scene.control.Tooltip.install(presentCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees present today"));
        javafx.scene.control.Tooltip.install(absentCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees absent today"));
        javafx.scene.control.Tooltip.install(lateCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees late today"));
        javafx.scene.control.Tooltip.install(leaveCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees on leave today"));

        cardsRow.getChildren().addAll(presentCard, absentCard, lateCard, leaveCard);
        
        // Filter Bar with improved spacing
        VBox filterPanel = new VBox(15);
        filterPanel.setPadding(new Insets(15));
        filterPanel.setStyle("-fx-background-color: white; -fx-background-radius: 6px; -fx-border-color: #e8e8e8; -fx-border-width: 1px; -fx-border-radius: 6px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 8, 0, 0, 2);");
        
        // Main filter row with three logical groups
        HBox filterRow = new HBox(25);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        
        // First column - Employee & Department
        VBox employeeDeptColumn = new VBox(8);
        employeeDeptColumn.setAlignment(Pos.CENTER_LEFT);
        
        HBox employeeRow = new HBox(10);
        employeeRow.setAlignment(Pos.CENTER_LEFT);
        Label empLabel = new Label("Employee:");
        empLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        empLabel.setStyle("-fx-text-fill: #374151;");
        empLabel.setPrefWidth(75);
        TextField searchField = new TextField();
        searchField.setPromptText("Search by ID or name...");
        searchField.setPrefWidth(180);
        searchField.setStyle(
            "-fx-background-color: #f8fafc; " +
            "-fx-border-color: #d1d5db; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 8px; " +
            "-fx-font-size: 14px; " +
            "-fx-font-family: 'Segoe UI'; " +
            "-fx-padding: 8px 12px; " +
            "-fx-cursor: text;"
        );
        // Add focus effects for professional appearance
        searchField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                searchField.setStyle(
                    "-fx-background-color: #ffffff; " +
                    "-fx-border-color: #3b82f6; " +
                    "-fx-border-width: 2px; " +
                    "-fx-border-radius: 8px; " +
                    "-fx-font-size: 14px; " +
                    "-fx-font-family: 'Segoe UI'; " +
                    "-fx-padding: 7px 11px; " +
                    "-fx-cursor: text; " +
                    "-fx-effect: dropshadow(gaussian, rgba(59, 130, 246, 0.15), 2, 0, 0, 1);"
                );
            } else {
                searchField.setStyle(
                    "-fx-background-color: #f8fafc; " +
                    "-fx-border-color: #d1d5db; " +
                    "-fx-border-width: 1px; " +
                    "-fx-border-radius: 8px; " +
                    "-fx-font-size: 14px; " +
                    "-fx-font-family: 'Segoe UI'; " +
                    "-fx-padding: 8px 12px; " +
                    "-fx-cursor: text;"
                );
            }
        });
        employeeRow.getChildren().addAll(empLabel, searchField);
        
        HBox deptRow = new HBox(10);
        deptRow.setAlignment(Pos.CENTER_LEFT);
        Label deptLabel = new Label("Department:");
        deptLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        deptLabel.setStyle("-fx-text-fill: #374151;");
        deptLabel.setPrefWidth(75);
        ComboBox<String> departmentFilter = new ComboBox<>();
        departmentFilter.setPrefWidth(180);
        departmentFilter.setStyle(
            "-fx-background-color: #f8fafc; " +
            "-fx-border-color: #d1d5db; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 8px; " +
            "-fx-font-size: 14px; " +
            "-fx-font-family: 'Segoe UI'; " +
            "-fx-padding: 6px 12px;"
        );
        
        // Load departments for dropdown
        departmentFilter.getItems().add("All Departments");
        java.util.List<String> depts = com.motorph.payroll.service.DashboardDataService.getDepartmentList();
        if (depts.isEmpty()) {
            departmentFilter.getItems().addAll("HR", "IT", "Finance", "Operations");
        } else {
            departmentFilter.getItems().addAll(depts);
        }
        departmentFilter.setValue("All Departments");
        deptRow.getChildren().addAll(deptLabel, departmentFilter);
        
        employeeDeptColumn.getChildren().addAll(employeeRow, deptRow);
        
        // Second column - Date Range
        VBox dateColumn = new VBox(8);
        dateColumn.setAlignment(Pos.CENTER_LEFT);
        dateColumn.setStyle("-fx-padding: 0 0 0 30px;");
        
        HBox fromRow = new HBox(10);
        fromRow.setAlignment(Pos.CENTER_LEFT);
        Label fromLabel = new Label("Date From:");
        fromLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        fromLabel.setStyle("-fx-text-fill: #374151;");
        fromLabel.setPrefWidth(75);
        TextField startDatePicker = new TextField(LocalDate.now().minusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        startDatePicker.setEditable(false);
        startDatePicker.setPrefWidth(110);
        startDatePicker.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #d1d5db; -fx-border-width: 1px; -fx-font-family: 'Segoe UI';");
        Button startCalBtn2 = new Button("", AppIcons.CALENDAR.toImageView(16));
        startCalBtn2.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
        startCalBtn2.setOnAction(e -> d.showCustomDatePicker(startDatePicker, startCalBtn2.getScene().getWindow()));
        HBox startPickerBox = new HBox(4, startDatePicker, startCalBtn2);
        startPickerBox.setAlignment(Pos.CENTER_LEFT);
        fromRow.getChildren().addAll(fromLabel, startPickerBox);
        
        HBox toRow = new HBox(10);
        toRow.setAlignment(Pos.CENTER_LEFT);
        Label toLabel = new Label("Date To:");
        toLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        toLabel.setStyle("-fx-text-fill: #374151;");
        toLabel.setPrefWidth(75);
        TextField endDatePicker = new TextField(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        endDatePicker.setEditable(false);
        endDatePicker.setPrefWidth(110);
        endDatePicker.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #d1d5db; -fx-border-width: 1px; -fx-font-family: 'Segoe UI';");
        Button endCalBtn2 = new Button("", AppIcons.CALENDAR.toImageView(16));
        endCalBtn2.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
        endCalBtn2.setOnAction(e -> d.showCustomDatePicker(endDatePicker, endCalBtn2.getScene().getWindow()));
        HBox endPickerBox = new HBox(4, endDatePicker, endCalBtn2);
        endPickerBox.setAlignment(Pos.CENTER_LEFT);
        toRow.getChildren().addAll(toLabel, endPickerBox);
        
        dateColumn.getChildren().addAll(fromRow, toRow);
        
        // Third column - Action Buttons
        VBox actionColumn = new VBox(8);
        actionColumn.setAlignment(Pos.CENTER_RIGHT);
        actionColumn.setStyle("-fx-padding: 8px 0 0 40px;");
        actionColumn.setMinWidth(280); // Ensure minimum width for buttons
        
        HBox buttonBox = new HBox(12);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setStyle("-fx-spacing: 8px;");
        
        Button filterBtn = new Button("🔍 Filter");
        filterBtn.setPrefWidth(95);
        filterBtn.setMinWidth(80);
        filterBtn.setStyle("-fx-background-color: #256b51; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 4px; -fx-cursor: hand;");
        
        Button clearBtn = new Button("🔄 Clear");
        clearBtn.setPrefWidth(85);
        clearBtn.setMinWidth(75);
        clearBtn.setStyle("-fx-background-color: #f59e0b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 4px; -fx-cursor: hand;");

        Button exportPdfBtn = new Button("Export PDF");
        exportPdfBtn.setPrefWidth(100);
        exportPdfBtn.setMinWidth(85);
        exportPdfBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 4px; -fx-cursor: hand;");

        buttonBox.getChildren().addAll(filterBtn, clearBtn, exportPdfBtn);
        actionColumn.getChildren().addAll(buttonBox);
        
        // Add all columns to main row
        filterRow.getChildren().addAll(employeeDeptColumn, dateColumn, new Region(), actionColumn);
        HBox.setHgrow(filterRow.getChildren().get(2), Priority.ALWAYS);
        
        filterPanel.getChildren().add(filterRow);

        // Table Panel
        VBox tablePanel = new VBox(0);
        tablePanel.setPadding(new Insets(10));
        tablePanel.setStyle("-fx-background-color: white; -fx-background-radius: 6px; -fx-border-color: #e8e8e8; -fx-border-width: 1px; -fx-border-radius: 6px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 8, 0, 0, 2);");
        
// Table with column structure
TableView<String[]> tbl = new TableView<>();
tbl.setPrefHeight(442);
tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
tbl.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        
String[][] cols = {{"Emp. ID","0"},{"Employee Name","1"},{"Department","2"},{"Date","3"},{"Log In","4"},{"Log Out","5"},{"Total Hours","6"},{"Supervisor","7"},{"Status","8"}};
int[] widths = {90, 150, 120, 95, 90, 90, 100, 120, 79};
for (int i = 0; i < cols.length; i++) {
    final int idx = Integer.parseInt(cols[i][1]);
    TableColumn<String[], String> c = new TableColumn<>(cols[i][0]);
    c.setPrefWidth(widths[i]);
    c.setStyle("-fx-border-color: #dee2e6; -fx-border-width: 1px 1px 1px 1px; -fx-padding: 8px; -fx-font-weight: bold; -fx-background-color: #f8f9fa;");
    c.setCellValueFactory(d -> { String[] r = d.getValue(); if (r.length <= idx) { log.error("SHORT ROW[attnd col=" + idx + "] len=" + r.length + " row=" + java.util.Arrays.toString(r)); return new javafx.beans.property.SimpleStringProperty(""); } return new javafx.beans.property.SimpleStringProperty(r[idx]); });
    if (cols[i][0].equals("Status")) {
        c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty); setText(empty || item == null ? null : item);
                if (!empty && item != null) {
                    boolean present = item.contains("Present") || item.contains("On Time");
                    boolean late = item.contains("Late");
                    String bg = present && !late ? "#dcfce7" : late ? "#fef3c7" : "#fee2e2";
                    String fg = present && !late ? "#16a34a" : late ? "#d97706" : "#dc2626";
                    setStyle("-fx-background-color:" + bg + ";-fx-text-fill:" + fg + ";-fx-font-weight:bold;-fx-alignment:CENTER;-fx-border-color: #dee2e6;-fx-border-width: 1px 1px 1px 1px;");
                } else setStyle("-fx-border-color: #dee2e6;-fx-border-width: 1px 1px 1px 1px;");
                    }
                });
            } else {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty); setText(empty || item == null ? null : item);
                        setStyle("-fx-border-color: #dee2e6;-fx-border-width: 1px 1px 1px 1px;-fx-padding: 6px;");
                    }
                });
            }
            tbl.getColumns().add(c);
        }
        
        tablePanel.getChildren().add(tbl);

        // Load attendance data with Department and Supervisor
        java.util.List<String[]> allRecords = com.motorph.payroll.service.DashboardDataService.getAttendanceRecords();
        if (allRecords.isEmpty()) {
            tbl.setPlaceholder(new Label("No attendance records found."));
        }
        tbl.getItems().addAll(allRecords);

        // Wire drill-down click handlers for summary cards (now that tbl and allRecords are in scope)
        presentCard.setOnMouseClicked(_ev -> {
            LocalDate today = LocalDate.now();
            tbl.getItems().setAll(allRecords.stream()
                .filter(r -> r[3].equals(today.toString()) && r[8].contains("Present"))
                .collect(java.util.stream.Collectors.toList()));
            tbl.setPlaceholder(new Label("No employees with 'Present' status today."));
        });
        absentCard.setOnMouseClicked(_ev -> {
            LocalDate today = LocalDate.now();
            tbl.getItems().setAll(allRecords.stream()
                .filter(r -> r[3].equals(today.toString()) && r[8].contains("Absent"))
                .collect(java.util.stream.Collectors.toList()));
            tbl.setPlaceholder(new Label("No employees with 'Absent' status today."));
        });
        lateCard.setOnMouseClicked(_ev -> {
            LocalDate today = LocalDate.now();
            tbl.getItems().setAll(allRecords.stream()
                .filter(r -> r[3].equals(today.toString()) && r[8].contains("Late"))
                .collect(java.util.stream.Collectors.toList()));
            tbl.setPlaceholder(new Label("No employees with 'Late' status today."));
        });
        leaveCard.setOnMouseClicked(_ev -> {
            java.util.List<String[]> leaveRows = com.motorph.payroll.service.DashboardDataService.getAllLeaveRequests("Approved");
            LocalDate today = LocalDate.now();
            java.util.List<String[]> onLeaveToday = leaveRows.stream()
                .filter(r -> {
                    try {
                        LocalDate start = LocalDate.parse(r[3]);
                        LocalDate end = LocalDate.parse(r[4]);
                        return !today.isBefore(start) && !today.isAfter(end);
                    } catch (Exception ex) { return false; }
                })
                .map(r -> new String[]{r[0], r[1], "", r[3], r[4], "", r[2], "", "On Leave"})
                .collect(java.util.stream.Collectors.toList());
            tbl.getItems().setAll(onLeaveToday);
            tbl.setPlaceholder(new Label("No employees on leave today."));
        });

        // Update summary cards with today's data
        Runnable updateCards = () -> {
            LocalDate today = LocalDate.now();
            int present = 0, absent = 0, late = 0, onLeave = 0;
            
            for (String[] record : allRecords) {
                try {
                    LocalDate recordDate = LocalDate.parse(record[3]);
                    if (recordDate.equals(today)) {
                        String status = record[8];
                        if (status.contains("Present")) present++;
                        else if (status.contains("Late")) late++;
                        else if (status.contains("Absent")) absent++;
                    }
                } catch (Exception ignored) { log.error("Ignored exception: " + ignored.getMessage()); }
            }
            
            // Count today's leave requests
            onLeave = com.motorph.payroll.service.DashboardDataService.getLeaveCountToday();
            
            presentCount.setText(String.valueOf(present));
            absentCount.setText(String.valueOf(absent));
            lateCount.setText(String.valueOf(late));
            leaveCount.setText(String.valueOf(onLeave));
        };
        
        updateCards.run();

        // Filter logic with department filtering
        filterBtn.setOnAction(e -> {
            String searchTerm = searchField.getText().toLowerCase().trim();
            LocalDate startDate = d.parseDateField(startDatePicker);
            LocalDate endDate = d.parseDateField(endDatePicker);
            String selectedDepartment = departmentFilter.getValue();
            
            tbl.getItems().clear();
            for (String[] record : allRecords) {
                // Search filter
                if (!searchTerm.isEmpty() && 
                    !record[0].contains(searchTerm) && 
                    !record[1].toLowerCase().contains(searchTerm)) continue;
                
                // Department filter
                if (!"All Departments".equals(selectedDepartment) && 
                    !record[2].equals(selectedDepartment)) continue;
                
                // Date filter
                try {
                    LocalDate recordDate = LocalDate.parse(record[3]);
                    if (startDate != null && recordDate.isBefore(startDate)) continue;
                    if (endDate != null && recordDate.isAfter(endDate)) continue;
                } catch (Exception ignored) { log.error("Ignored exception: " + ignored.getMessage()); }
                
                tbl.getItems().add(record);
            }
        });
        
        // Clear button functionality
        clearBtn.setOnAction(e -> {
            searchField.clear();
            departmentFilter.setValue("All Departments");
            startDatePicker.setText(LocalDate.now().minusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
            endDatePicker.setText(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
            tbl.getItems().clear();
            tbl.getItems().addAll(allRecords);
        });
        
        searchField.setOnKeyPressed(ke -> {
            if (ke.getCode() == javafx.scene.input.KeyCode.ENTER) filterBtn.fire();
        });

        // Export CSV button
        Button exportBtn = new Button("⬇ Export CSV");
        exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;" +
                           "-fx-padding:9 22;-fx-background-radius:5;-fx-min-width:130;");
        exportBtn.setOnAction(e -> {
            try {
                // Debug: Check if table has data
                if (tbl.getItems().isEmpty()) {
                    d.showAlert("No Data", "No attendance data available to export.");
                    return;
                }
                
                java.time.format.DateTimeFormatter dateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd");
                StringBuilder csv = new StringBuilder();
                csv.append("Emp ID,Employee,Department,Date,Log In,Log Out,Total Hours,Supervisor,Status\n");
                
                // Debug: Count records
                int recordCount = 0;
                
                for (String[] record : tbl.getItems()) {
                    recordCount++;
                    csv.append(String.join(",", record)).append("\n");
                }

                // Let the user choose where to save, then delegate the actual
                // file write to the dedicated CSV export service.
                String defaultFileName = "attendance_export_" + java.time.LocalDate.now().format(dateFormatter) + ".csv";
                java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                    d.stage, "Save Attendance Report", defaultFileName);

                if (file != null) {
                    com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                    d.showAlert("Export Successful", "Attendance data exported to: " + file.getAbsolutePath() + "\n\nRecords exported: " + recordCount);
                } else {
                    // User cancelled the save dialog
                    return;
                }
            } catch (Exception ex) {
                log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                d.showAlert("Export Failed", "Could not export data: " + ex.getMessage());
            }
        });

        HBox buttonRow = new HBox(10, filterBtn, clearBtn, exportBtn);
        buttonRow.setAlignment(Pos.CENTER_LEFT);

        // Export PDF functionality — exports what is currently visible in the table
        exportPdfBtn.setOnAction(e -> {
            java.util.List<String[]> visibleRows = new java.util.ArrayList<>(tbl.getItems());
            if (visibleRows.isEmpty()) {
                d.showAlert("No Data", "No attendance records to export. Apply filters or load data first.");
                return;
            }
            javafx.stage.FileChooser pdfChooser = new javafx.stage.FileChooser();
            pdfChooser.setTitle("Save Attendance Report (PDF)");
            pdfChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            pdfChooser.setInitialFileName("attendance_report_" + LocalDate.now() + ".pdf");
            java.io.File pdfFile = pdfChooser.showSaveDialog(d.stage);
            if (pdfFile == null) return;

            String period = startDatePicker.getText() + " - " + endDatePicker.getText();
            String selectedDept = departmentFilter.getValue() != null ? departmentFilter.getValue() : "All Departments";
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generateAttendanceReportPdf(visibleRows, period, selectedDept, d.currentUser.getFullName(), pdfFile)) {
                d.showAlert("PDF Exported", "Attendance report saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                d.showAlert("Export Failed", "Could not generate the attendance PDF.");
            }
        });

        container.getChildren().addAll(header, cardsRow, filterPanel, tablePanel);
        return container;
    }

    void openHRReports() {
        try {
            Stage reportsStage = new Stage();
            reportsStage.initModality(Modality.APPLICATION_MODAL);
            reportsStage.setTitle("HR Reports - MotorPH");
            reportsStage.setWidth(900);
            reportsStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(25));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            // Header
            Label titleLabel = new Label("HR Analytics & Reports");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));
            
            // Report type selection
            HBox reportBox = new HBox(15);
            reportBox.setAlignment(Pos.CENTER_LEFT);
            reportBox.setPadding(new Insets(10, 0, 10, 0));
            
            Label reportLabel = new Label("Select Report:");
            reportLabel.setFont(Font.font("Segoe UI", 13));
            
            ComboBox<String> reportType = new ComboBox<>();
            reportType.getItems().addAll(
                "Headcount Report",
                "Attendance Summary",
                "Leave Balance Report",
                "Turnover Report",
                "Performance Summary"
            );
            reportType.setValue("Headcount Report");
            reportType.setPrefWidth(200);
            
            Button generateReportBtn = new Button("Generate Report");
            generateReportBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5;");
            
            Button exportPdfBtn = new Button("Export as PDF");
            exportPdfBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 5;");
            
            reportBox.getChildren().addAll(reportLabel, reportType, generateReportBtn, exportPdfBtn);
            
            // Report preview area
            Label previewLabel = new Label("Report Preview");
            previewLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            previewLabel.setTextFill(Color.web("#495057"));
            
            // Sample headcount report table
            TableView<String[]> reportTable = new TableView<>();
            reportTable.setPrefHeight(400);
            reportTable.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5;");
            
            TableColumn<String[], String> deptCol = new TableColumn<>("Department");
            deptCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[0]));
            deptCol.setPrefWidth(150);
            
            TableColumn<String[], String> headcountCol = new TableColumn<>("Headcount");
            headcountCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[1]));
            headcountCol.setPrefWidth(100);
            
            TableColumn<String[], String> activeCol = new TableColumn<>("Active");
            activeCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[2]));
            activeCol.setPrefWidth(80);
            
            TableColumn<String[], String> inactiveCol = new TableColumn<>("Inactive");
            inactiveCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[3]));
            inactiveCol.setPrefWidth(80);
            
            TableColumn<String[], String> newHiresCol = new TableColumn<>("New Hires (YTD)");
            newHiresCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[4]));
            newHiresCol.setPrefWidth(120);
            
            reportTable.getColumns().addAll(deptCol, headcountCol, activeCol, inactiveCol, newHiresCol);
            
            // Sample data
            reportTable.getItems().addAll(
                new String[]{"Executive", "4", "4", "0", "0"},
                new String[]{"Finance", "8", "8", "0", "1"},
                new String[]{"HR", "5", "5", "0", "0"},
                new String[]{"IT", "12", "11", "1", "2"},
                new String[]{"Marketing", "6", "6", "0", "1"},
                new String[]{"Operations", "20", "19", "1", "3"}
            );
            
            // Close button
            Button closeBtn = new Button("Close");
            closeBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 10 25; -fx-background-radius: 5;");
            closeBtn.setOnAction(e -> reportsStage.close());
            
            layout.getChildren().addAll(titleLabel, reportBox, previewLabel, reportTable, closeBtn);
            
            Scene scene = new Scene(layout);
            reportsStage.setScene(scene);
            reportsStage.show();
            
        } catch (Exception e) {
            d.showAlert("Error", "Could not open HR Reports: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openAttendanceTracking() {
        try {
            Stage attStage = new Stage();
            attStage.setTitle("Attendance Tracking - MotorPH");
            attStage.setWidth(1000);
            attStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Attendance Tracking");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox filterBox = new HBox(10);
            filterBox.setAlignment(Pos.CENTER_LEFT);
            TextField fromDate = new TextField();
            fromDate.setEditable(false);
            fromDate.setPromptText("From");
            fromDate.setPrefWidth(100);
            Button fromCalBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
            fromCalBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
            fromCalBtn.setOnAction(e -> d.showCustomDatePicker(fromDate, fromCalBtn.getScene().getWindow()));
            TextField toDate = new TextField();
            toDate.setEditable(false);
            toDate.setPromptText("To");
            toDate.setPrefWidth(100);
            Button toCalBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
            toCalBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
            toCalBtn.setOnAction(e -> d.showCustomDatePicker(toDate, toCalBtn.getScene().getWindow()));
            ComboBox<String> deptCombo = new ComboBox<>();
            deptCombo.getItems().addAll("All Departments", "IT", "HR", "Finance", "Operations");
            deptCombo.setValue("All Departments");
            Button filterBtn = new Button("Filter");
            filterBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
            filterBox.getChildren().addAll(new Label("Period:"), fromDate, fromCalBtn, toDate, toCalBtn, new Label("Dept:"), deptCombo, filterBtn);
            
            HBox summaryBox = new HBox(15);
            summaryBox.setAlignment(Pos.CENTER);
            
            int _attPresent = d.getEmployeesPresentToday();
            int _attLate    = d.getEmployeesLateToday();
            int _attLeave   = d.getEmployeesOnLeaveToday();
            int _attAbsent  = Math.max(0, d.getActualEmployeeCount() - _attPresent - _attLeave);
            VBox presentCard = d.createSummaryCard("Present Today", String.valueOf(_attPresent), AppIcons.APPROVAL,   "#15803d");
            VBox absentCard  = d.createSummaryCard("Absent Today",  String.valueOf(_attAbsent),  AppIcons.PROFILE,    "#b91c1c");
            VBox lateCard    = d.createSummaryCard("Late Today",     String.valueOf(_attLate),    AppIcons.ATTENDANCE, "#b45309");
            VBox onLeaveCard = d.createSummaryCard("On Leave",       String.valueOf(_attLeave),   AppIcons.LEAVE,      "#1d4ed8");

            javafx.scene.control.Tooltip.install(presentCard,
                new javafx.scene.control.Tooltip(
                    "Employees who clocked in today via the Attendance module.\n" +
                    "Source: attendance_record WHERE date = today.\n" +
                    "Click for details."));
            javafx.scene.control.Tooltip.install(absentCard,
                new javafx.scene.control.Tooltip(
                    "Employees with no clock-in record today AND not on approved leave.\n" +
                    "Calculated: Total Active \u2212 Clocked In \u2212 On Leave.\n" +
                    "Click for details."));
            javafx.scene.control.Tooltip.install(lateCard,
                new javafx.scene.control.Tooltip(
                    "Employees who clocked in today with late_minutes > 0.\n" +
                    "Source: attendance_record WHERE date = today AND late_minutes > 0.\n" +
                    "Click for details."));
            javafx.scene.control.Tooltip.install(onLeaveCard,
                new javafx.scene.control.Tooltip(
                    "Employees with an approved leave request covering today.\n" +
                    "Source: leave_request WHERE status = 'Approved' AND today BETWEEN start_date AND end_date.\n" +
                    "Click for details."));

            for (VBox _c : new VBox[]{presentCard, absentCard, lateCard, onLeaveCard})
                _c.setCursor(javafx.scene.Cursor.HAND);

            summaryBox.getChildren().addAll(presentCard, absentCard, lateCard, onLeaveCard);
            
            TableView<String[]> attTable = new TableView<>();
            attTable.setPrefHeight(400);

            String[][] attCols = {{"Employee","1"},{"Date","3"},{"Clock In","4"},{"Clock Out","5"},{"Hours","6"},{"Status","8"}};
            for (String[] col : attCols) {
                final int idx = Integer.parseInt(col[1]);
                TableColumn<String[], String> tc = new TableColumn<>(col[0]);
                tc.setPrefWidth(col[0].equals("Employee") ? 200 : 120);
                tc.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                    d.getValue().length > idx ? d.getValue()[idx] : ""));
                attTable.getColumns().add(tc);
            }

            // Load real attendance data
            java.util.List<String[]> attRecords = com.motorph.payroll.service.DashboardDataService.getAttendanceRecords();
            attTable.getItems().addAll(attRecords);
            if (attRecords.isEmpty()) attTable.setPlaceholder(new Label("No attendance records found."));

            // Drill-down: clicking a summary card filters the table to that category
            presentCard.setOnMouseClicked(_ev -> {
                LocalDate today = LocalDate.now();
                attTable.getItems().setAll(attRecords.stream()
                    .filter(r -> r[3].equals(today.toString()) && r[8].contains("Present"))
                    .collect(java.util.stream.Collectors.toList()));
                attTable.setPlaceholder(new Label("No employees with 'Present' status today."));
            });
            absentCard.setOnMouseClicked(_ev -> {
                LocalDate today = LocalDate.now();
                attTable.getItems().setAll(attRecords.stream()
                    .filter(r -> r[3].equals(today.toString()) && r[8].contains("Absent"))
                    .collect(java.util.stream.Collectors.toList()));
                attTable.setPlaceholder(new Label("No employees with 'Absent' status today."));
            });
            lateCard.setOnMouseClicked(_ev -> {
                LocalDate today = LocalDate.now();
                attTable.getItems().setAll(attRecords.stream()
                    .filter(r -> r[3].equals(today.toString()) && r[8].contains("Late"))
                    .collect(java.util.stream.Collectors.toList()));
                attTable.setPlaceholder(new Label("No employees with 'Late' status today."));
            });
            onLeaveCard.setOnMouseClicked(_ev -> {
                java.util.List<String[]> leaveRows = com.motorph.payroll.service.DashboardDataService.getAllLeaveRequests("Approved");
                LocalDate today = LocalDate.now();
                java.util.List<String[]> onLeaveList = leaveRows.stream()
                    .filter(r -> {
                        try {
                            LocalDate start = LocalDate.parse(r[3]);
                            LocalDate end = LocalDate.parse(r[4]);
                            return !today.isBefore(start) && !today.isAfter(end);
                        } catch (Exception ex) { return false; }
                    })
                    .map(r -> new String[]{"", r[1], "", r[3], r[4], "", "", "", "On Leave"})
                    .collect(java.util.stream.Collectors.toList());
                attTable.getItems().setAll(onLeaveList);
                attTable.setPlaceholder(new Label("No employees on leave today."));
            });

            // Export CSV button
            Button exportBtn = new Button("Export CSV");
            exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:5;");
            exportBtn.setOnAction(e -> {
                if (attTable.getItems().isEmpty()) {
                    d.showAlert("No Data", "No attendance data to export.");
                    return;
                }
                java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                    attStage, "Save Attendance Report",
                    "attendance_report_" + java.time.LocalDate.now().toString().replace("-", "") + ".csv");
                if (file == null) return;
                try {
                    StringBuilder csv = new StringBuilder();
                    csv.append("Employee,Date,Clock In,Clock Out,Hours,Status\n");
                    for (String[] row : attTable.getItems()) {
                        csv.append(String.join(",", row)).append("\n");
                    }
                    com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                    d.showAlert("Export Successful", "Attendance report saved to:\n" + file.getAbsolutePath());
                } catch (Exception ex) {
                    d.showAlert("Export Failed", "Could not save file: " + ex.getMessage());
                }
            });

            HBox bottomBox = new HBox(10, exportBtn);
            bottomBox.setAlignment(Pos.CENTER_RIGHT);
            bottomBox.setPadding(new Insets(10, 0, 0, 0));

            layout.getChildren().addAll(titleLabel, filterBox, summaryBox, attTable, bottomBox);
            
            Scene scene = new Scene(layout);
            attStage.setScene(scene);
            attStage.show();
            
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Attendance Tracking: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openLeaveManagement() {
        try {
            Stage leaveStage = new Stage();
            leaveStage.setTitle("Leave Management - MotorPH");
            leaveStage.setWidth(1000);
            leaveStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Leave Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox filterBox = new HBox(10);
            filterBox.setAlignment(Pos.CENTER_LEFT);
            ComboBox<String> statusCombo = new ComboBox<>();
            statusCombo.getItems().addAll("All", "Pending", "Approved", "Rejected");
            statusCombo.setValue("Pending");
            ComboBox<String> typeCombo = new ComboBox<>();
            typeCombo.getItems().addAll("All Types", "Sick Leave", "Vacation Leave", "Emergency Leave");
            typeCombo.setValue("All Types");
            Button refreshBtn = new Button("Refresh");
            refreshBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
            filterBox.getChildren().addAll(new Label("Status:"), statusCombo, new Label("Type:"), typeCombo, refreshBtn);
            
            TableView<String> leaveTable = new TableView<>();
            leaveTable.setPrefHeight(400);

            TableColumn<String, String> reqIdCol = new TableColumn<>("Request ID");
            TableColumn<String, String> empNameCol = new TableColumn<>("Employee");
            empNameCol.setPrefWidth(150);
            TableColumn<String, String> leaveTypeCol = new TableColumn<>("Type");
            TableColumn<String, String> datesCol = new TableColumn<>("Dates");
            TableColumn<String, String> daysCol = new TableColumn<>("Days");
            TableColumn<String, String> reasonCol = new TableColumn<>("Reason");
            reasonCol.setPrefWidth(200);
            TableColumn<String, String> statusCol = new TableColumn<>("Status");
            leaveTable.getColumns().addAll(reqIdCol, empNameCol, leaveTypeCol, datesCol, daysCol, reasonCol, statusCol);

            leaveTable.getItems().addAll(
                "LR-001 - Juan Dela Cruz - Sick Leave - Mar 10-11, 2025 - 2 - Medical checkup - Pending",
                "LR-002 - Maria Santos - Vacation Leave - Mar 15-17, 2025 - 3 - Family trip - Pending",
                "LR-003 - Pedro Reyes - Emergency Leave - Mar 12, 2025 - 1 - Family emergency - Approved"
            );
            
            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER);

            Button viewBtn = new Button("View Details");
            Button approveBtn = new Button("Approve");
            approveBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            Button rejectBtn = new Button("Reject");
            rejectBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white;");
            
            approveBtn.setOnAction(e -> {
                String selected = leaveTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    d.showAlert("Approved", "Leave request approved successfully.\n\n" + selected);
                } else {
                    d.showAlert("Select Item", "Please select a leave request to approve");
                }
            });
            
            rejectBtn.setOnAction(e -> {
                String selected = leaveTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    d.showAlert("Rejected", "Leave request rejected.\n\n" + selected);
                } else {
                    d.showAlert("Select Item", "Please select a leave request to reject");
                }
            });
            
            actionBox.getChildren().addAll(viewBtn, approveBtn, rejectBtn);
            
            Label balanceLabel = new Label("Leave Balance Summary");
            balanceLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            balanceLabel.setTextFill(Color.web("#2c3e50"));
            
            // Get current user's leave balance for display
            double[] currentLeaveBalances = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveBalance(d.currentUser.getEmployeeId());
            
            HBox balanceBox = new HBox(20);
            balanceBox.setAlignment(Pos.CENTER_LEFT);
            balanceBox.getChildren().addAll(
                new Label("Sick Leave: " + String.format("%.0f", currentLeaveBalances[0]) + " days/year"),
                new Label("Vacation Leave: " + String.format("%.0f", currentLeaveBalances[1]) + " days/year"),
                new Label("Emergency Leave: " + String.format("%.0f", currentLeaveBalances[2]) + " days/year")
            );
            
            layout.getChildren().addAll(titleLabel, filterBox, leaveTable, actionBox, balanceLabel, balanceBox);
            
            Scene scene = new Scene(layout);
            leaveStage.setScene(scene);
            leaveStage.show();
            
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Leave Management: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openPayrollProcessingHR() {
        try {
            Stage payrollStage = new Stage();
            payrollStage.setTitle("Payroll Processing - MotorPH");
            payrollStage.setWidth(1000);
            payrollStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Payroll Processing");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox periodBox = new HBox(10);
            periodBox.setAlignment(Pos.CENTER_LEFT);
            ComboBox<String> monthCombo = new ComboBox<>();
            monthCombo.getItems().addAll("January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December");
            monthCombo.setValue("March");
            ComboBox<String> yearCombo = new ComboBox<>();
            yearCombo.getItems().addAll("2024", "2025");
            yearCombo.setValue("2025");
            ComboBox<String> periodCombo = new ComboBox<>();
            periodCombo.getItems().addAll("1st Half (1-15)", "2nd Half (16-30/31)");
            periodCombo.setValue("2nd Half (16-30/31)");
            Button processBtn = new Button("Process Payroll");
            processBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            periodBox.getChildren().addAll(new Label("Pay Period:"), monthCombo, yearCombo, periodCombo, processBtn);
            
            HBox summaryBox = new HBox(15);
            summaryBox.setAlignment(Pos.CENTER);
            summaryBox.getChildren().addAll(
                d.createSummaryCard("Total Employees", "50",     AppIcons.TEAM,        "#1d4ed8"),
                d.createSummaryCard("Gross Payroll",   "\u20B12.5M", AppIcons.MONEY,       "#15803d"),
                d.createSummaryCard("Deductions",      "\u20B1450K", AppIcons.RECEIPT,     "#b91c1c"),
                d.createSummaryCard("Net Payroll",     "\u20B12.05M",AppIcons.ANALYTICS,   "#0891b2")
            );
            
            TableView<String> payrollTable = new TableView<>();
            payrollTable.setPrefHeight(400);

            TableColumn<String, String> idCol = new TableColumn<>("ID");
            TableColumn<String, String> empCol = new TableColumn<>("Employee");
            empCol.setPrefWidth(180);
            TableColumn<String, String> basicCol = new TableColumn<>("Basic");
            TableColumn<String, String> allowancesCol = new TableColumn<>("Allowances");
            TableColumn<String, String> grossCol = new TableColumn<>("Gross");
            TableColumn<String, String> deductCol = new TableColumn<>("Deductions");
            TableColumn<String, String> netCol = new TableColumn<>("Net Pay");
            payrollTable.getColumns().addAll(idCol, empCol, basicCol, allowancesCol, grossCol, deductCol, netCol);

            payrollTable.getItems().addAll(
                "10001 - Juan Dela Cruz - ₱45,000 - ₱5,000 - ₱50,000 - ₱9,000 - ₱41,000",
                "10002 - Maria Santos - ₱40,000 - ₱4,000 - ₱44,000 - ₱8,000 - ₱36,000",
                "10003 - Pedro Reyes - ₱42,000 - ₱4,500 - ₱46,500 - ₱8,500 - ₱38,000"
            );
            
            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER);
            Button calculateBtn = new Button("Calculate All");
            calculateBtn.setStyle("-fx-background-color: #ffc107;");
            Button generateBtn = new Button("Generate Payslips");
            generateBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white;");
            Button exportBtn = new Button("Export to Bank Format");
            exportBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white;");
            
            processBtn.setOnAction(e -> d.showAlert("Processing", "Payroll processing initiated...\n\nCalculating salaries, deductions, and contributions"));
            generateBtn.setOnAction(e -> d.showAlert("Payslips", "Payslips generated and ready for distribution"));
            
            actionBox.getChildren().addAll(calculateBtn, generateBtn, exportBtn);
            
            layout.getChildren().addAll(titleLabel, periodBox, summaryBox, payrollTable, actionBox);
            
            Scene scene = new Scene(layout);
            payrollStage.setScene(scene);
            payrollStage.show();
            
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Payroll Processing: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openPerformanceManagement() {
        try {
            Stage perfStage = new Stage();
            perfStage.setTitle("Performance Management - MotorPH");
            perfStage.setWidth(1000);
            perfStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Performance Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox periodBox = new HBox(10);
            periodBox.setAlignment(Pos.CENTER_LEFT);
            ComboBox<String> periodCombo = new ComboBox<>();
            periodCombo.getItems().addAll("Q1 2025", "Q2 2025", "Q3 2025", "Q4 2025", "Annual 2024");
            periodCombo.setValue("Q1 2025");
            Button newEvalBtn = new Button("New Evaluation");
            newEvalBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            periodBox.getChildren().addAll(new Label("Period:"), periodCombo, newEvalBtn);
            
            HBox summaryBox = new HBox(15);
            summaryBox.setAlignment(Pos.CENTER);
            summaryBox.getChildren().addAll(
                d.createSummaryCard("Excellent",         "12", AppIcons.APPROVAL,    "#15803d"),
                d.createSummaryCard("Good",               "25", AppIcons.TRENDING_UP, "#0891b2"),
                d.createSummaryCard("Satisfactory",       "10", AppIcons.CLIPBOARD,   "#b45309"),
                d.createSummaryCard("Needs Improvement",  "3",  AppIcons.TOOL,        "#b91c1c")
            );
            
            TableView<String> perfTable = new TableView<>();
            perfTable.setPrefHeight(400);

            TableColumn<String, String> empIdCol = new TableColumn<>("ID");
            TableColumn<String, String> empNameCol = new TableColumn<>("Employee");
            empNameCol.setPrefWidth(180);
            TableColumn<String, String> deptCol = new TableColumn<>("Department");
            TableColumn<String, String> ratingCol = new TableColumn<>("Rating");
            TableColumn<String, String> scoreCol = new TableColumn<>("Score");
            TableColumn<String, String> statusCol = new TableColumn<>("Status");
            perfTable.getColumns().addAll(empIdCol, empNameCol, deptCol, ratingCol, scoreCol, statusCol);

            perfTable.getItems().addAll(
                "10001 - Juan Dela Cruz - IT - Excellent - 92% - Completed",
                "10002 - Maria Santos - HR - Good - 85% - Completed",
                "10003 - Pedro Reyes - Finance - Satisfactory - 75% - Pending Review"
            );
            
            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER);
            Button viewBtn = new Button("View Details");
            Button editBtn = new Button("Edit Evaluation");
            Button printBtn = new Button("Print Report");

            newEvalBtn.setOnAction(e -> d.showAlert("New Evaluation", "Performance evaluation form would open\n\nSections:\n- Goal Setting\n- Competency Assessment\n- Development Plan\n- Manager Comments"));

            actionBox.getChildren().addAll(viewBtn, editBtn, printBtn);

            Label goalsLabel = new Label("Department Goals - Q1 2025");
            goalsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            
            VBox goalsBox = new VBox(5);
            goalsBox.setPadding(new Insets(10));
            goalsBox.setStyle("-fx-background-color: white; -fx-background-radius: 5;");
            goalsBox.getChildren().addAll(
                new Label("• Achieve 95% employee satisfaction"),
                new Label("• Reduce turnover to below 5%"),
                new Label("• Complete all Q1 performance reviews"),
                new Label("• Launch new training programs")
            );
            
            layout.getChildren().addAll(titleLabel, periodBox, summaryBox, perfTable, actionBox, goalsLabel, goalsBox);
            
            Scene scene = new Scene(layout);
            perfStage.setScene(scene);
            perfStage.show();
            
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Performance Management: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    VBox createReportCard(String title, String description) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #e9ecef; -fx-border-width: 1; -fx-cursor: hand;");
        card.setPrefWidth(350);
        
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        Label descLabel = new Label(description);
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.web("#6c757d"));
        descLabel.setWrapText(true);
        
        Button viewBtn = new Button("View Report");
        viewBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
        viewBtn.setOnAction(e -> d.showAlert(title, "Report data would be displayed here\n\n" + description));
        
        card.getChildren().addAll(titleLabel, descLabel, viewBtn);
        
        card.setOnMouseEntered(e -> card.setStyle("-fx-background-color: #e3f2fd; -fx-background-radius: 8; -fx-border-color: #3498db; -fx-border-width: 1;"));
        card.setOnMouseExited(e -> card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #e9ecef; -fx-border-width: 1;"));
        
        return card;
    }
}
