package com.motorph.payroll.javafx;

import com.motorph.payroll.model.leave.LeaveRequest;
import com.motorph.payroll.model.leave.LeaveType;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.FileChooser;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.Duration;
import java.time.LocalTime;
import com.motorph.payroll.service.PayslipService;
import com.motorph.payroll.service.impl.PayslipServiceImpl;
import com.motorph.payroll.service.LeaveManagementService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;
import com.motorph.payroll.javafx.BaseDashboard.ModuleCard;
import com.motorph.payroll.javafx.BaseDashboard.LeaveBalanceData;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class EmployeeSelfServiceViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmployeeSelfServiceViews.class);

    private final BaseDashboard d;

    EmployeeSelfServiceViews(BaseDashboard d) {
        this.d = d;
    }

    int getEmployeeIdFromUsername(String username) {
        // For now, just try to parse as number - the database queries can cause startup issues
        try {
            return (int) Long.parseLong(username);
        } catch (NumberFormatException ex) {
            log.error("Could not parse employee ID from username: " + username);
            return -1; // Invalid ID
        }
    }

    VBox createEmployeeSelfServicePanel() {
        return d.createEmployeeCardDashboard();
    }

    VBox createEmployeeProfileContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY PROFILE");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        VBox infoCard = new VBox(10);
        infoCard.setPadding(new Insets(20));
        infoCard.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #b2dfdb; -fx-border-width: 1;");
        
        infoCard.getChildren().addAll(
            createInfoRow("Employee ID:", d.currentUser.getUsername()),
            createInfoRow("Name:", d.currentUser.getFullName()),
            createInfoRow("Department:", "IT Department"),
            createInfoRow("Position:", "Software Developer"),
            createInfoRow("Email:", d.currentUser.getUsername().toLowerCase() + "@motorph.com"),
            createInfoRow("Phone:", "(02) 8123-4567")
        );
        
        Button editBtn = new Button("Edit Profile");
        editBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold;");
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, infoCard, editBtn, spacer);
        return panel;
    }

    HBox createInfoRow(String label, String value) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        
        Label labelNode = new Label(label);
        labelNode.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        labelNode.setTextFill(Color.web("#008080"));
        
        Label valueNode = new Label(value);
        valueNode.setFont(Font.font("Segoe UI", 14));
        valueNode.setTextFill(Color.web("#006666"));
        
        row.getChildren().addAll(labelNode, valueNode);
        return row;
    }

    VBox createEmployeePayslipContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY PAYSLIPS");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        // Period selector
        HBox periodBox = new HBox(10);
        periodBox.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> monthCombo = new ComboBox<>();
        monthCombo.getItems().addAll("January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December");
        monthCombo.setValue("March");
        ComboBox<String> yearCombo = new ComboBox<>();
        yearCombo.getItems().addAll("2024", "2025");
        yearCombo.setValue("2025");
        Button viewBtn = new Button("View");
        viewBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        periodBox.getChildren().addAll(new Label("Period:"), monthCombo, yearCombo, viewBtn);
        
        // Payslip summary card
        VBox summaryCard = new VBox(10);
        summaryCard.setPadding(new Insets(20));
        summaryCard.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #b2dfdb; -fx-border-width: 1;");
        
        summaryCard.getChildren().addAll(
            createInfoRow("Basic Salary:", "₱45,000.00"),
            createInfoRow("Allowances:", "₱5,000.00"),
            createInfoRow("Gross Pay:", "₱50,000.00"),
            createInfoRow("Deductions:", "₱9,000.00"),
            createInfoRow("Net Pay:", "₱41,000.00")
        );
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, periodBox, summaryCard, spacer);
        return panel;
    }

    VBox createEmployeeLeaveContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("LEAVE MANAGEMENT");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        LeaveBalanceData lb0 = getCurrentEmployeeLeaveBalance();
        HBox balanceBox = new HBox(15);
        balanceBox.getChildren().addAll(
            d.createSummaryCard("Sick Leave",     String.format("%.0f days", lb0.sickLeave),      AppIcons.LEAVE, "#008080"),
            d.createSummaryCard("Vacation Leave", String.format("%.0f days", lb0.vacationLeave),  AppIcons.LEAVE, "#008080"),
            d.createSummaryCard("Emergency Leave",String.format("%.0f days", lb0.emergencyLeave), AppIcons.LEAVE, "#008080")
        );
        
        Button requestBtn = new Button("+ Request Leave");
        requestBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold;");
        requestBtn.setOnAction(e -> {
            if (d.employeeContentArea != null) {
                d.employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
            } else openLeaveRequest();
        });
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, balanceBox, requestBtn, spacer);
        return panel;
    }

    VBox createEmployeeAttendanceContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY ATTENDANCE");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        // Clock in/out buttons
        HBox clockBox = new HBox(15);
        clockBox.setAlignment(Pos.CENTER);
        
        Button clockInBtn = new Button("Clock In");
        clockInBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 15 40;");
        
        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 15 40;");
        clockOutBtn.setDisable(true);
        
        clockBox.getChildren().addAll(clockInBtn, clockOutBtn);
        
        // Attendance table
        TableView<String> table = new TableView<>();
        table.setPrefHeight(300);
        table.setStyle("-fx-border-color: #b2dfdb; -fx-border-radius: 8;");
        
        String[] cols = {"Date", "Clock In", "Clock Out", "Hours", "Status"};
        for (String col : cols) {
            TableColumn<String, String> column = new TableColumn<>(col);
            column.setPrefWidth(130);
            table.getColumns().add(column);
        }
        
        table.getItems().addAll(
            "Mar 9, 2025 - 08:00 AM - 05:00 PM - 9.0 - Present",
            "Mar 8, 2025 - 08:05 AM - 05:00 PM - 8.9 - Present",
            "Mar 7, 2025 - 08:00 AM - 05:00 PM - 9.0 - Present"
        );
        
        panel.getChildren().addAll(titleLabel, clockBox, table);
        return panel;
    }

    VBox createEmployeeBenefitsContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY BENEFITS");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        VBox benefitsCard = new VBox(10);
        benefitsCard.setPadding(new Insets(20));
        benefitsCard.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #b2dfdb; -fx-border-width: 1;");
        
        benefitsCard.getChildren().addAll(
            createInfoRow("Health Insurance:", "Active - Maxicare"),
            createInfoRow("Life Insurance:", "Active - ₱500,000 coverage"),
            createInfoRow("HDMF (Pag-IBIG):", "Active - Employee contribution"),
            createInfoRow("SSS:", "Active - Employee contribution"),
            createInfoRow("PhilHealth:", "Active - Employee contribution")
        );
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, benefitsCard, spacer);
        return panel;
    }

    VBox createCombinedAttendanceView() {
        d.schemaMigrator.ensureAttendanceUniqueConstraint();

        VBox page = new VBox(16);
        page.setPadding(new Insets(25));
        page.setStyle("-fx-background-color: #f8fafc;");
        page.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Header
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Button backBtn = new Button("← Back");
        backBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #008080; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 6 12;");
        backBtn.setOnAction(ev -> d.navigateInCurrentTab(d.createEmployeeCardDashboard()));

        Label titleLbl = new Label("ATTENDANCE");
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLbl.setTextFill(Color.web("#008080"));

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        headerRow.getChildren().addAll(backBtn, titleLbl, hSpacer);

        // TabPane
        javafx.scene.control.TabPane tabPane = new javafx.scene.control.TabPane();
        tabPane.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-background-color: #f8fafc;");

        // Tab 1: Clock In/Out
        javafx.scene.control.Tab clockTab = new javafx.scene.control.Tab("Clock In/Out");
        clockTab.setContent(createClockInOutPanel());
        tabPane.getTabs().add(clockTab);

        // Tab 2: My Timecard
        javafx.scene.control.Tab timecardTab = new javafx.scene.control.Tab("My Timecard");
        timecardTab.setContent(createEmployeeMyAttendanceView());
        tabPane.getTabs().add(timecardTab);

        VBox.setVgrow(tabPane, Priority.ALWAYS);
        page.getChildren().addAll(headerRow, tabPane);
        return page;
    }

    VBox createClockInOutPanel() {
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setStyle("-fx-background-color: #f8fafc;");

        Label titleLabel = new Label("Clock In / Clock Out");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.web("#2c3e50"));

        Label dateTimeLabel = new Label();
        dateTimeLabel.setFont(Font.font("Segoe UI", 13));
        dateTimeLabel.setTextFill(Color.web("#008080"));

        Label statusLabel = new Label("Status: Not Clocked In");
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        statusLabel.setTextFill(Color.web("#dc3545"));

        Label durationLabel = new Label("Session: 00:00:00");
        durationLabel.setFont(Font.font("Segoe UI", 16));
        durationLabel.setTextFill(Color.web("#495057"));

        Label overbreakLabel = new Label("");
        overbreakLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        overbreakLabel.setTextFill(Color.web("#dc3545"));
        overbreakLabel.setWrapText(true);

        Label lunchTimerLabel = new Label("");
        lunchTimerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #dee2e6;");
        VBox.setMargin(separator, new Insets(8, 0, 8, 0));

        HBox buttonContainer = new HBox(20);
        buttonContainer.setAlignment(Pos.CENTER);
        buttonContainer.setPadding(new Insets(20));
        buttonContainer.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);");

        Button clockInBtn = new Button("Clock In");
        clockInBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        clockInBtn.setPrefWidth(150);
        clockInBtn.setPrefHeight(45);
        clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-background-radius: 8;");

        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        clockOutBtn.setPrefWidth(150);
        clockOutBtn.setPrefHeight(45);
        clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-background-radius: 8;");
        clockOutBtn.setDisable(true);

        Button lunchBtn = new Button("Start Lunch");
        lunchBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        lunchBtn.setPrefWidth(150);
        lunchBtn.setPrefHeight(45);
        lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
        lunchBtn.setDisable(true);

        buttonContainer.getChildren().addAll(clockInBtn, lunchBtn, clockOutBtn);

        GridPane recordBox = new GridPane();
        recordBox.setPadding(new Insets(15));
        recordBox.setHgap(15);
        recordBox.setVgap(12);
        recordBox.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8;");
        recordBox.setMaxWidth(800);

        Label recordTitle = new Label("Today's Record");
        recordTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        recordTitle.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(recordTitle, 0, 0, 4, 1);

        Label clockInLabel = new Label("Clock In:");
        clockInLabel.setFont(Font.font("Segoe UI", 13));
        clockInLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(clockInLabel, 0, 1);

        Label clockInRecord = new Label("00:00:00");
        clockInRecord.setFont(Font.font("Consolas", 13));
        clockInRecord.setTextFill(Color.web("#28a745"));
        GridPane.setConstraints(clockInRecord, 1, 1);

        Label spacerLabel = new Label("               ");
        GridPane.setConstraints(spacerLabel, 2, 1);

        Label lunchStartLabel = new Label("Lunch Start:");
        lunchStartLabel.setFont(Font.font("Segoe UI", 13));
        lunchStartLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(lunchStartLabel, 3, 1);

        Label lunchStartRecord = new Label("00:00:00");
        lunchStartRecord.setFont(Font.font("Consolas", 13));
        lunchStartRecord.setTextFill(Color.web("#ffc107"));
        GridPane.setConstraints(lunchStartRecord, 4, 1);

        Label clockOutLabel = new Label("Clock Out:");
        clockOutLabel.setFont(Font.font("Segoe UI", 13));
        clockOutLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(clockOutLabel, 0, 2);

        Label clockOutRecord = new Label("00:00:00");
        clockOutRecord.setFont(Font.font("Consolas", 13));
        clockOutRecord.setTextFill(Color.web("#dc3545"));
        GridPane.setConstraints(clockOutRecord, 1, 2);

        Label lunchEndLabel = new Label("Lunch End:");
        lunchEndLabel.setFont(Font.font("Segoe UI", 13));
        lunchEndLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(lunchEndLabel, 3, 2);

        Label lunchEndRecord = new Label("00:00:00");
        lunchEndRecord.setFont(Font.font("Consolas", 13));
        lunchEndRecord.setTextFill(Color.web("#17a2b8"));
        GridPane.setConstraints(lunchEndRecord, 4, 2);

        Label overbreakLabelRow = new Label("Overbreak:");
        overbreakLabelRow.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        overbreakLabelRow.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(overbreakLabelRow, 0, 3);

        Label overbreakRecord = new Label("00:00:00");
        overbreakRecord.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        overbreakRecord.setTextFill(Color.web("#dc3545"));
        GridPane.setConstraints(overbreakRecord, 1, 3);

        recordBox.getChildren().addAll(recordTitle,
            clockInLabel, clockInRecord, spacerLabel, lunchStartLabel, lunchStartRecord,
            clockOutLabel, clockOutRecord, lunchEndLabel, lunchEndRecord,
            overbreakLabelRow, overbreakRecord);

        // Attendance History table
        Label historyTitle = new Label("Attendance History  (double-click Late / Overtime rows to add a note)");
        historyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        historyTitle.setTextFill(Color.web("#495057"));
        VBox.setMargin(historyTitle, new Insets(10, 0, 4, 0));

        TableView<String[]> historyTable = new TableView<>();
        historyTable.setPrefHeight(220);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        historyTable.setStyle(
            "-fx-border-color: #dee2e6; -fx-border-radius: 5; " +
            "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");

        TableColumn<String[], String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        dateCol.setPrefWidth(95);

        TableColumn<String[], String> inCol = new TableColumn<>("In");
        inCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        inCol.setPrefWidth(88);

        TableColumn<String[], String> lunchCol = new TableColumn<>("Lunch");
        lunchCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        lunchCol.setPrefWidth(50);

        TableColumn<String[], String> outCol = new TableColumn<>("Out");
        outCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        outCol.setPrefWidth(88);

        TableColumn<String[], String> hoursCol = new TableColumn<>("Net Hrs");
        hoursCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        hoursCol.setPrefWidth(55);

        TableColumn<String[], String> otCol = new TableColumn<>("OT Hrs");
        otCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        otCol.setPrefWidth(55);

        TableColumn<String[], String> lateCol = new TableColumn<>("Late");
        lateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        lateCol.setPrefWidth(62);
        lateCol.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || "--".equals(item)) { setText(null); setStyle(""); }
                else { setText(item); setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;"); }
            }
        });

        TableColumn<String[], String> overbreakCol = new TableColumn<>("Overbreak");
        overbreakCol.setCellValueFactory(d -> {
            String[] r = d.getValue();
            if (r.length <= 7) return new javafx.beans.property.SimpleStringProperty("");
            return new javafx.beans.property.SimpleStringProperty(r[7]);
        });
        overbreakCol.setPrefWidth(68);

        TableColumn<String[], String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));
        statusCol.setPrefWidth(105);
        statusCol.setCellFactory(col -> new TableCell<String[], String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.contains("Late") && (item.contains("Overtime") || item.contains("OT"))) {
                        setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;");
                    } else if (item.contains("Late")) {
                        setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;");
                    } else if (item.contains("Overtime") || item.contains("OT")) {
                        setStyle("-fx-text-fill: #0ea5e9; -fx-font-weight: bold;");
                    } else if (item.contains("Complete")) {
                        setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #6c757d;");
                    }
                }
            }
        });

        historyTable.getColumns().addAll(dateCol, inCol, lunchCol, outCol, hoursCol, otCol, lateCol, overbreakCol, statusCol);

        String empId = d.currentUser.getEmployeeId();
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> dbHistory = d.attendanceDAO.getAttendanceHistory(empId, 30);
        for (Map<String, Object> row : dbHistory) {
            try {
                historyTable.getItems().add(attendanceDbRowToDisplay(row));
            } catch (Exception rowEx) {
                log.error("attendanceDbRowToDisplay error (row skipped): " + rowEx.getMessage());
            }
        }
        if (historyTable.getItems().isEmpty()) {
            historyTable.getItems().add(new String[]{
                today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                "--", "--", "--", "--", "--", "--", "--", "No entries yet", today.toString()
            });
        }

        final LocalTime[] clockInTime    = new LocalTime[1];
        final LocalTime[] clockOutTime   = new LocalTime[1];
        final LocalTime[] lunchStartTime = new LocalTime[1];
        final LocalTime[] lunchEndTime   = new LocalTime[1];
        final boolean[]   isOnLunch      = {false};
        final boolean[]   isClockedIn    = {false};
        final Duration[]  overbreakDuration = {Duration.ZERO};

        final long      STD_LUNCH_MIN = 60L;
        final LocalTime STD_START     = LocalTime.of(8, 0, 0);

        for (Map<String, Object> row : dbHistory) {
            LocalDate rowSqlDate = (LocalDate) row.get("date");
            if (rowSqlDate == null || !rowSqlDate.equals(today)) continue;

            LocalTime dbIn         = (LocalTime) row.get("time_in");
            LocalTime dbOut        = (LocalTime) row.get("time_out");
            LocalTime dbLunchStart = (LocalTime) row.get("break_out");
            LocalTime dbLunchEnd   = (LocalTime) row.get("break_in");
            LocalTime dbOverbreak  = (LocalTime) row.get("over_break");

            final DateTimeFormatter R12H = DateTimeFormatter.ofPattern("hh:mm:ss a");
            if (dbIn != null) {
                clockInTime[0] = dbIn;
                isClockedIn[0] = true;
                clockInRecord.setText(clockInTime[0].format(R12H));
                clockInBtn.setDisable(true);
                clockOutBtn.setDisable(false);
                lunchBtn.setDisable(false);
                boolean isLate = clockInTime[0].isAfter(STD_START);
                statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
                statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));
            }
            if (dbLunchStart != null) {
                lunchStartTime[0] = dbLunchStart;
                lunchStartRecord.setText(lunchStartTime[0].format(R12H));
            }
            if (dbLunchEnd != null) {
                lunchEndTime[0] = dbLunchEnd;
                lunchEndRecord.setText(lunchEndTime[0].format(R12H));
                if (dbOverbreak != null) {
                    Duration ob = Duration.between(LocalTime.MIDNIGHT, dbOverbreak);
                    overbreakDuration[0] = ob;
                    if (ob.toMinutes() > 0) {
                        overbreakRecord.setText(String.format("%02d:%02d:%02d",
                            ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
                    }
                }
            }
            if (dbOut != null) {
                clockOutTime[0] = dbOut;
                clockOutRecord.setText(clockOutTime[0].format(R12H));
                clockOutBtn.setDisable(true);
                lunchBtn.setDisable(true);
                statusLabel.setText("Status: Clocked Out");
                statusLabel.setTextFill(Color.web("#6c757d"));
            }
            break;
        }

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                dateTimeLabel.setText(java.time.LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy - hh:mm:ss a")));

                if (isClockedIn[0] && clockOutTime[0] == null) {
                    LocalTime nowTime = LocalTime.now();
                    Duration session  = Duration.between(clockInTime[0], nowTime);

                    long completedLunchMin = 0L;
                    if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                        long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                        completedLunchMin = Math.max(actual, STD_LUNCH_MIN);
                    }
                    Duration net = session.minusMinutes(completedLunchMin);
                    if (net.isNegative()) net = Duration.ZERO;

                    if (isOnLunch[0]) {
                        Duration liveL = Duration.between(lunchStartTime[0], nowTime);
                        long lunchMin  = liveL.toMinutes();
                        long remaining = STD_LUNCH_MIN - lunchMin;
                        if (remaining > 0) {
                            lunchTimerLabel.setText(String.format(
                                "🍽 LUNCH: %02d:%02d:%02d (%d min remaining)",
                                liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), remaining));
                            lunchTimerLabel.setTextFill(Color.web("#17a2b8"));
                        } else {
                            lunchTimerLabel.setText(String.format(
                                "⚠ OVERBREAK: %02d:%02d:%02d (%d min over limit)",
                                liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), -remaining));
                            lunchTimerLabel.setTextFill(Color.web("#dc3545"));
                        }
                    } else {
                        lunchTimerLabel.setText("");
                    }

                    if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                        long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                        if (actual > STD_LUNCH_MIN) {
                            overbreakLabel.setText(String.format(
                                "⚠ OVERBREAK DEDUCTED: %d min from working hours", actual - STD_LUNCH_MIN));
                            overbreakLabel.setTextFill(Color.web("#dc3545"));
                        } else {
                            overbreakLabel.setText("");
                        }
                    }

                    durationLabel.setText(String.format("Session: %02d:%02d:%02d",
                        net.toHours(), net.toMinutesPart(), net.toSecondsPart()));
                }
            })
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();

        clockInBtn.setOnAction(e -> {
            clockInTime[0] = LocalTime.now();
            isClockedIn[0] = true;
            final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
            String timeStr = clockInTime[0].format(FMT12);
            clockInRecord.setText(timeStr);

            boolean isLate = clockInTime[0].isAfter(STD_START);
            statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
            statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));

            String lateStr = "--";
            if (isLate) {
                Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                lateStr = String.format("%02d:%02d:%02d",
                    lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
            }

            clockInBtn.setDisable(true);
            clockOutBtn.setDisable(false);
            lunchBtn.setDisable(false);

            d.attendanceDAO.saveAttendanceRecord(empId, today, clockInTime[0], null, null, null, null);

            boolean updated = false;
            for (int i = 0; i < historyTable.getItems().size(); i++) {
                String[] r = historyTable.getItems().get(i);
                if (r.length >= 10 && today.toString().equals(r[9])) {
                    r[1] = timeStr;
                    r[6] = lateStr;
                    r[8] = isLate ? "Late (In Progress)" : "In Progress";
                    historyTable.getItems().set(i, r);
                    updated = true;
                    break;
                }
            }
            if (!updated) {
                historyTable.getItems().removeIf(r -> r.length >= 9 && "No entries yet".equals(r[8]));
                String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                historyTable.getItems().add(0, new String[]{
                    todayDisp, timeStr, "--", "--", "--", "--", lateStr, "--",
                    isLate ? "Late (In Progress)" : "In Progress", today.toString()
                });
            }
            historyTable.refresh();
            d.addTransactionToHistory("Clocked In");
            d.showAlert("Clock In", "You have successfully clocked in at " + timeStr);
        });

        lunchBtn.setOnAction(e -> {
            if (!isOnLunch[0]) {
                lunchStartTime[0] = LocalTime.now();
                isOnLunch[0] = true;
                String timeStr = lunchStartTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                lunchStartRecord.setText(timeStr);

                lunchBtn.setText("End Lunch Break");
                lunchBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-background-radius: 8;");
                statusLabel.setText("Status: On Lunch Break");
                statusLabel.setTextFill(Color.web("#ffc107"));
                clockOutBtn.setDisable(true);
                lunchTimerLabel.setText("🍽 LUNCH STARTED — 60:00 remaining");
                lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

                d.attendanceDAO.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], null, null);
                d.showAlert("Lunch Break", "Lunch break started at " + timeStr +
                    "\n\nNote: 1 hour limit. Excess will be tagged as overbreak.");
            } else {
                lunchEndTime[0] = LocalTime.now();
                isOnLunch[0] = false;
                String timeStr = lunchEndTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                lunchEndRecord.setText(timeStr);

                long actualLunchMin = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                Duration ob = Duration.ZERO;
                if (actualLunchMin > STD_LUNCH_MIN) {
                    ob = Duration.ofMinutes(actualLunchMin - STD_LUNCH_MIN);
                    long overH = ob.toHours();
                    long overM = ob.toMinutesPart();
                    overbreakRecord.setText(String.format("%02d:%02d:00", overH, overM));
                    overbreakDuration[0] = ob;

                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Overbreak Warning");
                    alert.setHeaderText("Lunch Break Exceeded 1 Hour Limit");
                    alert.setContentText(String.format(
                        "Lunch Duration: %02d:%02d%nAllowed: 1:00%nOverbreak: %02d:%02d%n%n" +
                        "The overbreak time will be deducted from your working hours.",
                        actualLunchMin / 60, actualLunchMin % 60, overH, overM));
                    alert.showAndWait();
                } else {
                    overbreakDuration[0] = Duration.ZERO;
                    overbreakRecord.setText("00:00:00");
                }

                lunchTimerLabel.setText("");
                lunchBtn.setText("Start Lunch Break");
                lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
                statusLabel.setText("Status: Clocked In");
                statusLabel.setTextFill(Color.web("#28a745"));
                clockOutBtn.setDisable(false);

                LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
                d.attendanceDAO.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], lunchEndTime[0], obTime);

                String lunchStr = String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60);
                for (int i = 0; i < historyTable.getItems().size(); i++) {
                    String[] r = historyTable.getItems().get(i);
                    if (r.length >= 10 && today.toString().equals(r[9])) {
                        r[2] = lunchStr;
                        historyTable.getItems().set(i, r);
                        break;
                    }
                }
                historyTable.refresh();
            }
        });

        clockOutBtn.setOnAction(e -> {
            clockOutTime[0] = LocalTime.now();
            final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
            String timeStr = clockOutTime[0].format(FMT12);
            clockOutRecord.setText(timeStr);

            Duration gross = Duration.between(clockInTime[0], clockOutTime[0]);
            long actualLunchMin = (lunchStartTime[0] != null && lunchEndTime[0] != null)
                ? Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes() : 0L;
            long effectiveLunchMin = Math.max(actualLunchMin, STD_LUNCH_MIN);
            Duration net = gross.minusMinutes(effectiveLunchMin);
            if (net.isNegative()) net = Duration.ZERO;

            long   netH     = net.toHours();
            long   netM     = net.toMinutesPart();
            double netHours = netH + netM / 60.0;
            double otHours  = Math.max(0.0, netHours - 8.0);

            boolean isLate = clockInTime[0].isAfter(STD_START);
            boolean isOT   = otHours > 0.001;
            String lateStr = "--";
            if (isLate) {
                Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                lateStr = String.format("%02d:%02d:%02d",
                    lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
            }

            String status;
            if      (isLate && isOT) status = "Late + Overtime";
            else if (isLate)         status = "Late";
            else if (isOT)           status = "Overtime";
            else                     status = "Complete";

            statusLabel.setText("Status: " + status);
            statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : isOT ? "#0ea5e9" : "#16a34a"));

            clockOutBtn.setDisable(true);
            lunchBtn.setDisable(true);
            timeline.stop();

            Duration ob      = overbreakDuration[0];
            LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
            d.attendanceDAO.saveAttendanceRecord(empId, today,
                clockInTime[0], clockOutTime[0], lunchStartTime[0], lunchEndTime[0], obTime);

            d.addTransactionToHistory("Clocked Out");

            for (int i = 0; i < historyTable.getItems().size(); i++) {
                String[] r = historyTable.getItems().get(i);
                if (r.length >= 10 && today.toString().equals(r[9])) {
                    String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                    String inTime    = clockInTime[0].format(FMT12);
                    String outTime   = clockOutTime[0].format(FMT12);
                    String lunchStr  = actualLunchMin > 0
                        ? String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60) : "--";
                    String netStr    = String.format("%02d:%02d", netH, netM);
                    String otStr     = otHours > 0.001 ? String.format("%.2f", otHours) : "--";
                    String obStr     = ob.toMinutes() > 0
                        ? String.format("%02d:%02d:%02d", ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()) : "--";
                    historyTable.getItems().set(i, new String[]{
                        todayDisp, inTime, lunchStr, outTime, netStr, otStr, lateStr, obStr, status, today.toString()
                    });
                    break;
                }
            }
            historyTable.refresh();

            StringBuilder msg = new StringBuilder();
            msg.append("Clocked out at ").append(timeStr).append("\n\n");
            msg.append("Net Working Hours: ").append(String.format("%02d:%02d", netH, netM)).append("\n");
            msg.append("Status: ").append(status).append("\n");
            if (otHours > 0.001) msg.append(String.format("Overtime: %.2f hrs%n", otHours));
            if (ob.toMinutes() > 0)
                msg.append(String.format("Overbreak Deducted: %02d:%02d:%02d",
                    ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
            d.showAlert("Clock Out", msg.toString());
        });

        historyTable.setOnMouseClicked(mouseEvent -> {
            if (mouseEvent.getClickCount() != 2) return;
            String[] sel = historyTable.getSelectionModel().getSelectedItem();
            if (sel == null || sel.length < 10) return;
            String rowStatus = sel[8];
            boolean needsNote = rowStatus.contains("Late")
                || rowStatus.contains("Overtime") || rowStatus.contains("OT")
                || rowStatus.contains("Overbreak");
            if (!needsNote) return;
            try {
                LocalDate noteDate = LocalDate.parse(sel[9]);
                showAttendanceNoteDialog(empId, noteDate, rowStatus, sel[0]);
            } catch (Exception ex) { log.error("[BaseDashboard] " + ex.getMessage()); }
        });

        layout.getChildren().addAll(
            titleLabel, dateTimeLabel, separator,
            statusLabel, durationLabel, lunchTimerLabel, overbreakLabel,
            buttonContainer, recordBox,
            historyTitle, historyTable);

        return layout;
    }

    VBox createEmployeeMyAttendanceView() {
        String empId = String.valueOf(d.currentUser.getEmployeeId());

        VBox page = new VBox(16);
        page.setPadding(new Insets(25));
        page.setStyle("-fx-background-color: #f8fafc;");
        page.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // ── Header ──────────────────────────────────────────────
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label titleLbl = new Label("MY TIMECARD");
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLbl.setTextFill(Color.web("#008080"));

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        headerRow.getChildren().addAll(titleLbl, hSpacer);

        // ── Filter row ────────────────────────────────────────
        HBox filterRow = new HBox(12);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(12));
        filterRow.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 8;");

        Label fromLbl = new Label("From:");
        fromLbl.setFont(Font.font("Segoe UI", 12));
        javafx.scene.control.DatePicker fromPicker = new javafx.scene.control.DatePicker(LocalDate.now().withDayOfMonth(1));
        fromPicker.setPrefWidth(140);

        Label toLbl = new Label("To:");
        toLbl.setFont(Font.font("Segoe UI", 12));
        javafx.scene.control.DatePicker toPicker = new javafx.scene.control.DatePicker(LocalDate.now());
        toPicker.setPrefWidth(140);

        Button loadBtn = new Button("Load");
        loadBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 7 18;");

        Button exportBtn = new Button("Export PDF");
        exportBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 7 18;");
        exportBtn.setDisable(true);

        filterRow.getChildren().addAll(fromLbl, fromPicker, toLbl, toPicker, loadBtn, exportBtn);

        // ── Table ───────────────────────────────────────────────
        @SuppressWarnings("unchecked")
        TableView<String[]> tbl = new TableView<>();
        tbl.setStyle("-fx-border-color: #e2e8f0; -fx-border-radius: 8;");
        VBox.setVgrow(tbl, Priority.ALWAYS);
        tbl.setPlaceholder(new Label("Select a date range and click Load."));

        String[] colNames  = {"Date","Day","Time In","Break Out","Break In","Time Out","Total Hours","Remarks"};
        int[]    colWidths = {70,  60,  80,  80,  80,  80,  90,  90};
        int[]    colIdx    = {5,   6,   7,   8,   9,   10,  11,  12};
        for (int i = 0; i < colNames.length; i++) {
            final int fi = colIdx[i];
            TableColumn<String[], String> col = new TableColumn<>(colNames[i]);
            col.setPrefWidth(colWidths[i]);
            col.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(
                data.getValue().length > fi ? data.getValue()[fi] : ""));
            tbl.getColumns().add(col);
        }

        java.util.List<String[]> tableData = new java.util.ArrayList<>();

        loadBtn.setOnAction(ev -> {
            LocalDate s = fromPicker.getValue();
            LocalDate en = toPicker.getValue();
            if (s == null || en == null || s.isAfter(en)) {
                d.showAlert("Validation", "Select a valid date range.");
                return;
            }
            loadBtn.setDisable(true);
            loadBtn.setText("Loading…");
            new Thread(() -> {
                java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                    .getEmployeeTimecard(empId, s, en);
                javafx.application.Platform.runLater(() -> {
                    tableData.clear();
                    tableData.addAll(rows);
                    tbl.getItems().setAll(rows);
                    exportBtn.setDisable(rows.isEmpty());
                    loadBtn.setDisable(false);
                    loadBtn.setText("Load");
                    if (rows.isEmpty())
                        d.showAlert("No Data", "No attendance records found for the selected period.");
                });
            }).start();
        });

        exportBtn.setOnAction(ev -> {
            if (tableData.isEmpty()) { d.showAlert("No Data", "Load attendance records first."); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Save My Timecard");
            fc.setInitialFileName("MyTimecard_" + empId + "_" + LocalDate.now() + ".pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            java.io.File pdfFile = fc.showSaveDialog(d.stage);
            if (pdfFile == null) return;

            java.util.List<java.util.Map<String, Object>> pdfRows = new java.util.ArrayList<>();
            for (String[] r : tableData) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("empId",        r.length > 0  ? r[0]  : "");
                map.put("employeeName", r.length > 1  ? r[1]  : "");
                map.put("position",     r.length > 2  ? r[2]  : "");
                map.put("department",   r.length > 3  ? r[3]  : "");
                map.put("periodEndDate",r.length > 4  ? r[4]  : "");
                map.put("date",         r.length > 5  ? r[5]  : "");
                map.put("day",          r.length > 6  ? r[6]  : "");
                map.put("timeIn",       r.length > 7  ? r[7]  : "");
                map.put("breakOut",     r.length > 8  ? r[8]  : "");
                map.put("breakIn",      r.length > 9  ? r[9]  : "");
                map.put("timeOut",      r.length > 10 ? r[10] : "");
                map.put("totalHours",   r.length > 11 ? r[11] : "");
                map.put("remarks",      r.length > 12 ? r[12] : "");
                pdfRows.add(map);
            }
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generateAttendanceTimecardPdf(pdfRows, d.currentUser.getFullName(), pdfFile)) {
                d.showAlert("PDF Exported", "Timecard saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                d.showAlert("Export Failed", "Could not generate the timecard PDF.");
            }
        });

        page.getChildren().addAll(headerRow, filterRow, tbl);
        return page;
    }

    Node createEmbeddedProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(BaseDashboard.class.getResource("/com/motorph/payroll/javafx/view/EmployeeProfile.fxml"));
            Parent root = loader.load();
            EmployeeProfileController controller = loader.getController();
            controller.setCurrentUser(d.currentUser);
            if (root instanceof Region) ((Region) root).setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            return root;
        } catch (Exception e) {
            d.showAlert("Error", "Could not load Profile: " + e.getMessage());
            return new Label("Profile unavailable");
        }
    }

    Node createEmbeddedPayslip() {
        try {
            d.employeePayslipView = new PayslipView();
            d.employeePayslipView.setEmployeeId(d.currentUser.getUsername());
            
            // Refresh payslip data to ensure latest is shown
            d.employeePayslipView.refreshPayslipData();
            
            VBox content = d.employeePayslipView.createContent();
            content.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            return content;
        } catch (Exception e) {
            d.showAlert("Error", "Could not load Payslips: " + e.getMessage());
            return new Label("Payslips unavailable");
        }
    }

    Node createEmployeeLeaveManagementPage() {
        
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        

        // Header
        Label pageTitle = new Label("My Leave Management");
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pageTitle.setTextFill(Color.web("#1e293b"));
        Button applyLeaveBtn = new Button("+ Apply for Leave");
        applyLeaveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 22; -fx-background-radius: 6;");
        applyLeaveBtn.setOnMouseEntered(e -> applyLeaveBtn.setStyle("-fx-background-color: #15803d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 22; -fx-background-radius: 6;"));
        applyLeaveBtn.setOnMouseExited(e -> applyLeaveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 22; -fx-background-radius: 6;"));
        applyLeaveBtn.setOnAction(e -> {
            d.employeeContentArea.getChildren().setAll(createEmbeddedLeave());
        });
        Region titleSpacer = new Region();
        HBox.setHgrow(titleSpacer, Priority.ALWAYS);
        HBox headerRow = new HBox(15, pageTitle, titleSpacer, applyLeaveBtn);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        // Balance stats - get real data from database
        double[] leaveBalances = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveBalance(d.currentUser.getEmployeeId());
        HBox statsRow = new HBox(15);
        statsRow.getChildren().addAll(
            d.createSummaryCard("Sick Leave",      String.format("%.0f days", leaveBalances[0]), AppIcons.LEAVE, "#008080"),
            d.createSummaryCard("Vacation Leave",  String.format("%.0f days", leaveBalances[1]), AppIcons.LEAVE, "#008080"),
            d.createSummaryCard("Emergency Leave", String.format("%.0f days", leaveBalances[2]), AppIcons.LEAVE, "#008080")
        );

        // History table
        Label histTitle = new Label("Leave Request History");
        histTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        histTitle.setTextFill(Color.web("#374151"));

        TableView<String[]> tbl = new TableView<>();
        tbl.setPrefHeight(360);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setPlaceholder(new Label("No leave requests yet. Click '+ Apply for Leave' to submit one."));
        VBox.setVgrow(tbl, Priority.ALWAYS);

        // row: [0]request_id [1]type [2]start [3]end [4]days [5]reason [6]attachment [7]status [8]submitted
        String[][] empColDefs = {{"Type","1"},{"Start","2"},{"End","3"},{"Days","4"},{"Attachment","6"},{"Status","7"},{"Submitted","8"}};
        int[] empColW = {115, 90, 90, 50, 130, 100, 145};
        for (int i = 0; i < empColDefs.length; i++) {
            final int idx2 = Integer.parseInt(empColDefs[i][1]);
            TableColumn<String[], String> c2 = new TableColumn<>(empColDefs[i][0]);
            c2.setPrefWidth(empColW[i]);
            c2.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[idx2]));
            if ("Status".equals(empColDefs[i][0])) {
                c2.setCellFactory(col2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item);
                        if (!empty && item != null) {
                            String bg = item.equals("Approved") ? "#dcfce7" : item.equals("Rejected") ? "#fee2e2"
                                      : item.equals("Received") ? "#dbeafe" : item.equals("Cancelled") ? "#f3f4f6" : "#f1f5f9";
                            String fg = item.equals("Approved") ? "#16a34a" : item.equals("Rejected") ? "#dc2626"
                                      : item.equals("Received") ? "#2563eb" : item.equals("Cancelled") ? "#6b7280" : "#475569";
                            setStyle("-fx-background-color:" + bg + ";-fx-text-fill:" + fg + ";-fx-font-weight:bold;-fx-alignment:CENTER;");
                        } else setStyle("");
                    }
                });
            }
            if ("Attachment".equals(empColDefs[i][0])) {
                c2.setCellFactory(col2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : (item.equals("\u2014") || item.equals("—") ? "—" : "\uD83D\uDCCE " + item));
                        setStyle(empty || item == null || item.equals("—") || item.equals("\u2014") ? "-fx-text-fill:#94a3b8;" : "-fx-text-fill:#0ea5e9;");
                    }
                });
            }
            tbl.getColumns().add(c2);
        }

        // Cancel-Leave action column
        TableColumn<String[], Void> actionCol = new TableColumn<>("Action");
        actionCol.setPrefWidth(115);
        actionCol.setCellFactory(col2 -> new javafx.scene.control.TableCell<String[], Void>() {
            private final Button cancelLeaveBtn = new Button("Cancel Leave");
            {
                cancelLeaveBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 4 10; -fx-background-radius: 4; -fx-cursor: hand;");
                cancelLeaveBtn.setOnAction(ev2 -> {
                    if (getIndex() < 0 || getIndex() >= getTableView().getItems().size()) return;
                    String[] row = getTableView().getItems().get(getIndex());
                    String st2 = row[7];
                    LocalDate sd2;
                    try { sd2 = LocalDate.parse(row[2]); } catch (Exception ex2) { sd2 = LocalDate.now().plusDays(100); }
                    boolean allowed = st2.equals("Sent") || st2.equals("Received")
                        || (st2.equals("Approved") && LocalDate.now().isBefore(sd2.minusDays(3)));
                    if (!allowed) {
                        String errMsg = st2.equals("Approved")
                            ? "Approved leave can only be cancelled more than 3 days before the start date (" + row[2] + ")."
                            : "This leave cannot be cancelled (status: " + st2 + ").";
                        d.showAlert("Cannot Cancel", errMsg);
                        return;
                    }
                    Alert ca = new Alert(Alert.AlertType.CONFIRMATION);
                    ca.setTitle("Cancel Leave Request");
                    ca.setHeaderText("Cancel this leave request?");
                    ca.setContentText("Type: " + row[1] + "\nDate: " + row[2] + " to " + row[3] + "\n\nThis action cannot be undone.");
                    ca.showAndWait().ifPresent(resp2 -> {
                        if (resp2 == ButtonType.OK) {
                            try {
                                com.motorph.payroll.model.leave.ApprovalResult result =
                                    LeaveManagementService.getInstance().cancelLeave(
                                        Long.parseLong(row[0]), d.currentUser.getFullName());
                                if (result.isSuccess()) {
                                    refreshLeaveBalanceDisplay();
                                    refreshLeaveStatusDisplay();
                                    d.showAlert("Cancelled", "Your leave request has been cancelled.");
                                    d.employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
                                } else {
                                    d.showAlert("Error", "Cancellation failed: " + result.getMessage());
                                }
                            } catch (Exception ex3) {
                                d.showAlert("Error", "Cancellation failed: " + ex3.getMessage());
                            }
                        }
                    });
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null); return;
                }
                String[] row = getTableView().getItems().get(getIndex());
                String st2 = row[7];
                LocalDate sd2;
                try { sd2 = LocalDate.parse(row[2]); } catch (Exception ex2) { sd2 = LocalDate.now().plusDays(100); }
                boolean canCancel = st2.equals("Sent") || st2.equals("Received")
                    || (st2.equals("Approved") && LocalDate.now().isBefore(sd2.minusDays(3)));
                cancelLeaveBtn.setDisable(!canCancel);
                cancelLeaveBtn.setOpacity(canCancel ? 1.0 : 0.35);
                setGraphic(cancelLeaveBtn);
            }
        });
        tbl.getColumns().add(actionCol);

        // Load history
        try {
            java.util.List<String[]> rows =
                com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveHistory(d.currentUser.getUsername());
            tbl.getItems().addAll(rows);
            if (rows.isEmpty()) {
                tbl.setPlaceholder(new Label("No leave requests found. Click '+ Apply for Leave' to submit one."));
            }
        } catch (Exception ex2) {
            log.error("Error loading leave history: " + ex2.getMessage());
            tbl.setPlaceholder(new Label("Error loading history: " + ex2.getMessage()));
        }

        layout.getChildren().addAll(headerRow, statsRow, new Separator(), histTitle, tbl);
        
        ScrollPane spLeave = new ScrollPane(layout);
        spLeave.setFitToWidth(true);
        spLeave.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        spLeave.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        
        return spLeave;
    }

    Node createEmbeddedLeave() {
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Button backToLeave = new Button("← Back to Leave Management");
        backToLeave.setStyle("-fx-background-color: transparent; -fx-text-fill: #008080; -fx-font-weight: bold; -fx-padding: 0; -fx-cursor: hand;");
        backToLeave.setOnAction(ev -> {
            d.employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
        });

        Label titleLabel = new Label("Submit Leave Request");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        Label employeeInfo = new Label("Employee: " + d.currentUser.getFullName() + " (ID: " + d.currentUser.getUsername() + ")");
        employeeInfo.setFont(Font.font("Segoe UI", 13));
        employeeInfo.setTextFill(Color.web("#6c757d"));

        Label typeLabel = new Label("Leave Type:");
        typeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        ComboBox<String> leaveTypeCombo = new ComboBox<>();
        leaveTypeCombo.getItems().addAll("Sick Leave", "Vacation Leave", "Emergency Leave", "Maternity Leave", "Paternity Leave", "Personal Leave");
        leaveTypeCombo.setPromptText("Select leave type");
        leaveTypeCombo.setPrefWidth(300);
        final LeaveBalanceData leaveBalance1 = getCurrentEmployeeLeaveBalance();
        leaveTypeCombo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if ("Emergency Leave".equals(newVal) || "Maternity Leave".equals(newVal)
                    || "Paternity Leave".equals(newVal) || "Personal Leave".equals(newVal)) {
                d.showAlert("Not Available", "Additional leave not implemented yet. This is for AOOP.");
                leaveTypeCombo.getSelectionModel().clearSelection();
            } else if ("Sick Leave".equals(newVal) && leaveBalance1.sickLeave <= 0) {
                d.showAlert("No Balance", "You have zero remaining sick leave balance.");
                leaveTypeCombo.getSelectionModel().clearSelection();
            } else if ("Vacation Leave".equals(newVal) && leaveBalance1.vacationLeave <= 0) {
                d.showAlert("No Balance", "You have zero remaining vacation leave balance.");
                leaveTypeCombo.getSelectionModel().clearSelection();
            }
        });

        Label startDateLabel = new Label("Start Date:");
        startDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        TextField startDatePicker = new TextField();
        startDatePicker.setEditable(false);
        startDatePicker.setPromptText("MM/DD/YYYY");
        startDatePicker.setPrefWidth(255);
        Button startCalBtn1 = new Button("", AppIcons.CALENDAR.toImageView(16));
        startCalBtn1.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        startCalBtn1.setOnAction(e -> d.showCustomDatePicker(startDatePicker, startCalBtn1.getScene().getWindow()));
        HBox startDateBox = new HBox(5, startDatePicker, startCalBtn1);

        Label endDateLabel = new Label("End Date:");
        endDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        TextField endDatePicker = new TextField();
        endDatePicker.setEditable(false);
        endDatePicker.setPromptText("MM/DD/YYYY");
        endDatePicker.setPrefWidth(255);
        Button endCalBtn1 = new Button("", AppIcons.CALENDAR.toImageView(16));
        endCalBtn1.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        endCalBtn1.setOnAction(e -> d.showCustomDatePicker(endDatePicker, endCalBtn1.getScene().getWindow()));
        HBox endDateBox = new HBox(5, endDatePicker, endCalBtn1);

        Label reasonLabel = new Label("Reason for Leave:");
        reasonLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        TextArea reasonTextArea = new TextArea();
        reasonTextArea.setPromptText("Please provide details about your leave request...");
        reasonTextArea.setPrefRowCount(4);
        reasonTextArea.setPrefWidth(300);
        reasonTextArea.setWrapText(true);

        Label uploadLabel = new Label("Supporting Documents (Optional):");
        uploadLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        Label selectedFileLabel = new Label("No file selected");
        selectedFileLabel.setFont(Font.font("Segoe UI", 12));
        selectedFileLabel.setTextFill(Color.web("#6c757d"));
        selectedFileLabel.setWrapText(true);
        selectedFileLabel.setMaxWidth(300);
        final File[] selectedFile = new File[1];
        Button uploadBtn = new Button("Attach File", AppIcons.PAPERCLIP.toImageView(16));
        uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;");
        uploadBtn.setOnMouseEntered(ev -> uploadBtn.setStyle("-fx-background-color: #138496; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
        uploadBtn.setOnMouseExited(ev -> uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
        uploadBtn.setOnAction(ev -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Supporting Document");
            fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
            );
            File file = fc.showOpenDialog(d.stage);
            if (file != null) { selectedFile[0] = file; selectedFileLabel.setText(file.getName()); selectedFileLabel.setTextFill(Color.web("#28a745")); }
        });
        HBox uploadBox = new HBox(10);
        uploadBox.setAlignment(Pos.CENTER_LEFT);
        uploadBox.getChildren().addAll(uploadBtn, selectedFileLabel);

        Button submitBtn = new Button("Submit Request");
        submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
        submitBtn.setOnMouseEntered(ev -> submitBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
        submitBtn.setOnMouseExited(ev -> submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
        cancelBtn.setOnMouseEntered(ev -> cancelBtn.setStyle("-fx-background-color: #5a6268; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
        cancelBtn.setOnMouseExited(ev -> cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

        submitBtn.setOnAction(ev -> {
            String leaveType = leaveTypeCombo.getSelectionModel().getSelectedItem();
            LocalDate startDate = d.parseDateField(startDatePicker);
            LocalDate endDate = d.parseDateField(endDatePicker);
            String reason = reasonTextArea.getText().trim();
            if (leaveType == null) { d.showAlert("Validation Error", "Please select a leave type."); return; }
            if (startDate == null || endDate == null) { d.showAlert("Validation Error", "Please select both start and end dates."); return; }
            if (endDate.isBefore(startDate)) { d.showAlert("Validation Error", "End date cannot be before start date."); return; }
            if (reason.isEmpty()) { d.showAlert("Validation Error", "Please provide a reason for your leave request."); return; }
            long daysRequested = d.calculateBusinessDays(startDate, endDate);
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Leave Request");
            confirm.setHeaderText("Submit Leave Request?");
            String fileAttachment = selectedFile[0] != null ? "\nAttached: " + selectedFile[0].getName() : "";
            confirm.setContentText(String.format("Leave Type: %s%nDuration: %d day(s)%nFrom: %s%nTo: %s%s%n%nProceed with submission?",
                leaveType, daysRequested, startDate, endDate, fileAttachment));
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    LeaveType leaveTypeEnum =
                        LeaveType.fromDisplayName(leaveType);
                    com.motorph.payroll.model.leave.LeaveRequestResult result =
                        com.motorph.payroll.service.LeaveManagementService.getInstance().applyForLeave(
                            d.currentUser.getUsername(), d.currentUser.getFullName(),
                            leaveTypeEnum, startDate, endDate,
                            (double) daysRequested, reason,
                            selectedFile[0] != null ? selectedFile[0].getName() : null
                        );
                    if (!result.isSuccess()) {
                        d.showAlert("Error", result.getMessage());
                        return;
                    }
                    d.showAlert("Success", String.format("Leave request submitted!%n%nType: %s%nDays: %d%nFrom: %s%nTo: %s%n%nStatus: Sent — awaiting HR review.",
                        leaveType, daysRequested, startDate, endDate));
                    
                    // Immediately update the Leave Status stats card to "Sent"
                    refreshLeaveStatusDisplay();

                    d.employeeDashboardPanel = d.createEmployeeCardDashboard();
                    d.employeeDashboardPanel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                    d.employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
                }
            });
        });
        cancelBtn.setOnAction(ev -> {
            d.employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
        });
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));
        buttonBox.getChildren().addAll(cancelBtn, submitBtn);
        layout.getChildren().addAll(backToLeave, titleLabel, employeeInfo, new Separator(),
            typeLabel, leaveTypeCombo, startDateLabel, startDateBox,
            endDateLabel, endDateBox, reasonLabel, reasonTextArea,
            uploadLabel, uploadBox, buttonBox);
        ScrollPane sp = new ScrollPane(layout);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return sp;
    }

    Node createEmbeddedAttendance() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Label titleLabel = new Label("Attendance Management");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#2c3e50"));

        Label employeeLabel = new Label("Employee: " + d.currentUser.getFullName() + " (ID: " + d.currentUser.getUsername() + ")");
        employeeLabel.setFont(Font.font("Segoe UI", 14));
        employeeLabel.setTextFill(Color.web("#6c757d"));

        Label dateTimeLabel = new Label();
        dateTimeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        dateTimeLabel.setTextFill(Color.web("#008080"));

        Label statusLabel = new Label("Status: Not Clocked In");
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        statusLabel.setTextFill(Color.web("#dc3545"));

        Button clockInBtn = new Button("Clock In");
        clockInBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;");
        clockInBtn.setOnMouseEntered(ev -> clockInBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));
        clockInBtn.setOnMouseExited(ev -> clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));

        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;");
        clockOutBtn.setOnMouseEntered(ev -> clockOutBtn.setStyle("-fx-background-color: #c82333; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));
        clockOutBtn.setOnMouseExited(ev -> clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));
        clockOutBtn.setDisable(true);

        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20));
        buttonBox.getChildren().addAll(clockInBtn, clockOutBtn);

        Label clockInRecord = new Label("Clock In: --");
        clockInRecord.setFont(Font.font("Segoe UI", 14));
        clockInRecord.setTextFill(Color.web("#28a745"));

        Label clockOutRecord = new Label("Clock Out: --");
        clockOutRecord.setFont(Font.font("Segoe UI", 14));
        clockOutRecord.setTextFill(Color.web("#dc3545"));

        Label durationRecord = new Label("Duration: --");
        durationRecord.setFont(Font.font("Segoe UI", 14));
        durationRecord.setTextFill(Color.web("#007bff"));

        VBox recordBox = new VBox(10);
        recordBox.setPadding(new Insets(15));
        recordBox.setStyle("-fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
        recordBox.setMaxWidth(500);
        Label recordTitle = new Label("Today's Attendance Record");
        recordTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        recordTitle.setTextFill(Color.web("#2c3e50"));
        recordBox.getChildren().addAll(recordTitle, clockInRecord, clockOutRecord, durationRecord);

        final LocalDateTime[] clockInTime = new LocalDateTime[1];
        final LocalDateTime[] clockOutTime = new LocalDateTime[1];

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), ev -> {
                dateTimeLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy - hh:mm:ss a")));
                if (clockInTime[0] != null && clockOutTime[0] == null) {
                    long h = ChronoUnit.HOURS.between(clockInTime[0], LocalDateTime.now());
                    long m = ChronoUnit.MINUTES.between(clockInTime[0], LocalDateTime.now()) % 60;
                    long s = ChronoUnit.SECONDS.between(clockInTime[0], LocalDateTime.now()) % 60;
                    durationRecord.setText(String.format("Duration: %02d:%02d:%02d", h, m, s));
                }
            })
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();

        clockInBtn.setOnAction(ev -> {
            clockInTime[0] = LocalDateTime.now();
            String timeStr = clockInTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
            clockInRecord.setText("Clock In: " + timeStr);
            statusLabel.setText("Status: Clocked In");
            statusLabel.setTextFill(Color.web("#28a745"));
            clockInBtn.setDisable(true);
            clockOutBtn.setDisable(false);
            d.showAlert("Clock In", "You have successfully clocked in at " + timeStr);
            timeline.stop();
            d.showFloatingClock(clockInTime);
        });

        clockOutBtn.setOnAction(ev -> {
            clockOutTime[0] = LocalDateTime.now();
            String timeStr = clockOutTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
            clockOutRecord.setText("Clock Out: " + timeStr);
            statusLabel.setText("Status: Clocked Out");
            statusLabel.setTextFill(Color.web("#dc3545"));
            clockOutBtn.setDisable(true);
            long h = ChronoUnit.HOURS.between(clockInTime[0], clockOutTime[0]);
            long m = ChronoUnit.MINUTES.between(clockInTime[0], clockOutTime[0]) % 60;
            durationRecord.setText(String.format("Duration: %02d:%02d", h, m));
            d.showAlert("Clock Out", "Clocked out at " + timeStr + "\nTotal Duration: " + String.format("%02d:%02d", h, m));
        });

        layout.getChildren().addAll(titleLabel, employeeLabel, new Separator(),
            dateTimeLabel, statusLabel, buttonBox, recordBox);
        return layout;
    }

    Node createEmbeddedBenefits() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Label titleLabel = new Label("My Benefits");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));

        VBox benefitsCard = new VBox(12);
        benefitsCard.setPadding(new Insets(20));
        benefitsCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #b2dfdb; -fx-border-width: 1; -fx-border-radius: 8;");
        benefitsCard.setMaxWidth(600);

        String[][] benefits = {
            {"Rice Subsidy", "₱1,500 / month"},
            {"Clothing Allowance", "₱1,000 / month"},
            {"Phone Allowance", "₱1,000 / month"},
            {"Health Insurance", "Active"},
            {"Pag-IBIG (HDMF)", "Active"},
            {"PhilHealth", "Active"},
            {"SSS", "Active"}
        };

        for (String[] b : benefits) {
            HBox row = new HBox();
            row.setAlignment(Pos.CENTER_LEFT);
            Label nameLabel = new Label(b[0]);
            nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            nameLabel.setTextFill(Color.web("#374151"));
            nameLabel.setPrefWidth(200);
            Label valueLabel = new Label(b[1]);
            valueLabel.setFont(Font.font("Segoe UI", 14));
            valueLabel.setTextFill(Color.web("#008080"));
            row.getChildren().addAll(nameLabel, valueLabel);
            benefitsCard.getChildren().add(row);
        }

        layout.getChildren().addAll(titleLabel, benefitsCard);
        return layout;
    }

    void openEmployeeProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(BaseDashboard.class.getResource("/com/motorph/payroll/javafx/view/EmployeeProfile.fxml"));
            Parent root = loader.load();
            
            EmployeeProfileController controller = loader.getController();
            controller.setCurrentUser(d.currentUser);
            
            Stage profileStage = new Stage();
            profileStage.setTitle("My Profile - MotorPH");
            profileStage.setScene(new Scene(root, 1000, 700));
            profileStage.setResizable(false);
            profileStage.centerOnScreen();
            profileStage.show();
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Profile: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    String[] getLatestPayslipInfo() {
        try {
            PayslipService payslipService = new PayslipServiceImpl();
            List<Map<String, Object>> payslips = payslipService.getEmployeePayslips(d.currentUser.getUsername());
            
            if (payslips != null && !payslips.isEmpty()) {
                // Get the latest payslip (first in list)
                Map<String, Object> latestPayslip = payslips.get(0);
                
                // Format the display using period dates - maintain original format
                Object startDateObj = latestPayslip.get("periodStartDate");
                
                if (startDateObj instanceof LocalDate) {
                    LocalDate startDate = (LocalDate) startDateObj;
                    
                    // Format like original hardcoded version: "Jan 2025"
                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
                    String display = startDate.format(fmt);
                    String status = "Available";
                    
                    return new String[]{display, status};
                } else {
                    return new String[]{"Invalid Date", "Error"};
                }
            } else {
                return new String[]{"No Payslip", "Not Generated"};
            }
            
        } catch (Exception e) {
            log.error("Error fetching latest payslip info: " + e.getMessage());
            return new String[]{"Error", "N/A"};
        }
    }

    String[] getLatestLeaveStatusInfo() {
        return com.motorph.payroll.service.DashboardDataService.getLatestLeaveStatus(d.currentUser.getUsername());
    }

    void showLeaveStatusHistory() {

        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30, 40, 30, 40));
        layout.setStyle("-fx-background-color: #f8fafc;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Header with back button and title
        HBox headerRow = new HBox(20);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        
        final javafx.animation.Timeline[] timerHolder = {null};
        Button backBtn = d.createStandardBackButton("← Back to Dashboard");
        backBtn.setOnAction(e -> {
            if (timerHolder[0] != null) timerHolder[0].stop();
            d.navigateBackToEmployeeSelfService();
        });
        
        Region leftSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);
        
        Button requestLeaveBtn = new Button("+ Request Leave");
        requestLeaveBtn.setStyle(
            "-fx-background-color: #16a34a; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 24; " +
            "-fx-background-radius: 6; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(22, 163, 74, 0.3), 4, 0, 0, 2);"
        );
        requestLeaveBtn.setOnMouseEntered(e -> requestLeaveBtn.setStyle(
            "-fx-background-color: #15803d; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 24; " +
            "-fx-background-radius: 6; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(22, 163, 74, 0.4), 6, 0, 0, 2);"
        ));
        requestLeaveBtn.setOnMouseExited(e -> requestLeaveBtn.setStyle(
            "-fx-background-color: #16a34a; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 24; " +
            "-fx-background-radius: 6; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(22, 163, 74, 0.3), 4, 0, 0, 2);"
        ));
        requestLeaveBtn.setOnAction(e -> {
            openLeaveRequest();
            // Refresh the page after leave request
            Platform.runLater(() -> showLeaveStatusHistory());
        });
        
        Region rightSpacer = new Region();
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);
        
        Label title = new Label("My Leave Request History");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        title.setTextFill(Color.web("#0f172a"));
        
        headerRow.getChildren().addAll(backBtn, leftSpacer, requestLeaveBtn, rightSpacer, title);

        // Professional table container
        VBox tableContainer = new VBox(10);
        tableContainer.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 10; " +
            "-fx-background-radius: 10; " +
            "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.08), 10, 0, 0, 4);"
        );
        tableContainer.setPadding(new Insets(20));
        
        TableView<String[]> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 8; " +
            "-fx-background-radius: 8; " +
            "-fx-table-cell-border-color: #e2e8f0; " +
            "-fx-focus-color: transparent; " +
            "-fx-faint-focus-color: transparent;"
        );
        tbl.setMinHeight(400);
        tbl.setFixedCellSize(40);
        
        String[][] cols = {
            {"Type", "leave_type"},
            {"Start Date", "start_date"},
            {"End Date", "end_date"},
            {"Days", "days_requested"},
            {"Status", "status"},
            {"Attachment", "attachment"},
            {"Submitted", "submitted_at"},
            {"Actions", "actions"}
        };
        int[] widths = {110, 100, 100, 60, 100, 110, 180, 100};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<String[], String> c = new TableColumn<>(cols[i][0]);
            c.setPrefWidth(widths[i]);
            c.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[idx]));
            
            // Add professional styling to all columns with center alignment for specific columns
            if (cols[i][0].equals("Days") || cols[i][0].equals("Start Date") || 
                cols[i][0].equals("End Date") || cols[i][0].equals("Actions")) {
                c.setStyle("-fx-alignment: CENTER; -fx-padding: 8px;");
            } else {
                c.setStyle("-fx-padding: 8px;");
            }
            
            // Style the Status column with color-coded text only (no background)
            if (cols[i][0].equals("Status")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setStyle("");
                            return;
                        }
                        
                        setText(item);
                        
                        // Color-code the text based on status
                        String textColor = item.equals("Approved") ? "#16a34a" : item.equals("Rejected") ? "#dc2626"
                                         : item.equals("Received") ? "#2563eb" : item.equals("Cancelled") ? "#6b7280" : "#475569";
                        
                        setStyle("-fx-alignment: CENTER; -fx-text-fill: " + textColor + "; -fx-font-weight: bold; -fx-font-size: 12px;");
                    }
                });
            }
            // Style the Attachment column with clickable links or icons
            else if (cols[i][0].equals("Attachment")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setText(null);
                            setGraphic(null);
                            setStyle("");
                            return;
                        }
                        
                        if (item == null || item.equals("None") || item.isEmpty()) {
                            setText("—");
                            setGraphic(null);
                            setStyle("-fx-alignment: CENTER; -fx-text-fill: #cbd5e1; -fx-font-size: 12px;");
                        } else {
                            Label fileLabel = new Label(" " + item, AppIcons.PAPERCLIP.toImageView(12));
                            fileLabel.setFont(Font.font("Segoe UI", 12));
                            fileLabel.setStyle("-fx-text-fill: #3b82f6; -fx-underline: true; -fx-cursor: hand;");
                            fileLabel.setOnMouseClicked(e -> {
                                if (e.getClickCount() == 1) {
                                    d.showAlert("Attachment", "Attachment: " + item + "\n\nNote: File viewing functionality to be implemented.");
                                }
                            });
                            setText(null);
                            setGraphic(fileLabel);
                            setStyle("-fx-alignment: CENTER;");
                        }
                    }
                });
            }
            // Format Submitted column to show full date and time
            else if (cols[i][0].equals("Submitted")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setStyle("");
                        } else {
                            try {
                                // Parse the timestamp and format it nicely
                                java.time.LocalDateTime ts = java.time.LocalDateTime.parse(item.replace(' ', 'T'));
                                java.time.format.DateTimeFormatter formatter = 
                                    java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
                                String formatted = ts.format(formatter);
                                setText(formatted);
                                setStyle("-fx-alignment: CENTER; -fx-font-size: 12px;");
                            } catch (Exception e) {
                                setText(item);
                                setStyle("-fx-alignment: CENTER; -fx-font-size: 12px;");
                            }
                        }
                    }
                });
            }
            // Center-align Days column
            else if (cols[i][0].equals("Days")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item);
                        setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-font-size: 12px;");
                    }
                });
            }
            // Center-align Start Date and End Date columns
            else if (cols[i][0].equals("Start Date") || cols[i][0].equals("End Date")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                        } else {
                            try {
                                // Format date nicely
                                LocalDate date = LocalDate.parse(item);
                                java.time.format.DateTimeFormatter formatter = 
                                    java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy");
                                setText(date.format(formatter));
                            } catch (Exception e) {
                                setText(item);
                            }
                        }
                        setStyle("-fx-alignment: CENTER; -fx-font-size: 12px;");
                    }
                });
            }
            // Actions column with Cancel button - centered
            else if (cols[i][0].equals("Actions")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    private final Button cancelBtn = new Button("Cancel");
                    
                    {
                        cancelBtn.setStyle(
                            "-fx-background-color: #dc2626; " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 11px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-padding: 5 14; " +
                            "-fx-background-radius: 4; " +
                            "-fx-cursor: hand;"
                        );
                        cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle(
                            "-fx-background-color: #b91c1c; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 5 14; -fx-background-radius: 4; -fx-cursor: hand;"
                        ));
                        cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle(
                            "-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 5 14; -fx-background-radius: 4; -fx-cursor: hand;"
                        ));
                    }
                    
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(null);
                        setStyle("-fx-alignment: CENTER;");
                        
                        if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                            setGraphic(null);
                            return;
                        }
                        
                        String[] rowData = getTableRow().getItem();
                        String status = rowData[4]; // Status column
                        String startDateStr = rowData[1]; // Start date column
                        
                        // Show cancel button if status is Sent, Received, or Approved
                        if ((status.equals("Sent") || status.equals("Received") || status.equals("Approved"))) {
                            try {
                                LocalDate startDate = LocalDate.parse(startDateStr);
                                LocalDate today = LocalDate.now();
                                long daysUntilStart = ChronoUnit.DAYS.between(today, startDate);

                                // Enable cancel only if 3 or more days before start date
                                if (daysUntilStart >= 3) {
                                    cancelBtn.setDisable(false);
                                    cancelBtn.setOnAction(e -> {
                                        cancelLeaveRequest(rowData);
                                    });
                                    setGraphic(cancelBtn);
                                } else {
                                    Label disabledLabel = new Label("Non-cancellable");
                                    disabledLabel.setFont(Font.font("Segoe UI", 10));
                                    disabledLabel.setStyle("-fx-text-fill: #94a3b8;");
                                    setGraphic(disabledLabel);
                                }
                            } catch (Exception ex) {
                                setGraphic(null);
                            }
                        } else {
                            // Show appropriate label based on leave request status
                            if (status.equals("Approved")) {
                                Label availedLabel = new Label("Availed");
                                availedLabel.setFont(Font.font("Segoe UI", 11));
                                availedLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-style: italic;");
                                setGraphic(availedLabel);
                            } else if (status.equals("Rejected")) {
                                Label rejectedLabel = new Label("Rejected");
                                rejectedLabel.setFont(Font.font("Segoe UI", 11));
                                rejectedLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                                setGraphic(rejectedLabel);
                            } else if (status.equals("Cancelled")) {
                                Label cancelledLabel = new Label("Self-Cancelled");
                                cancelledLabel.setFont(Font.font("Segoe UI", 11));
                                cancelledLabel.setStyle("-fx-text-fill: #6b7280; -fx-font-style: italic;");
                                setGraphic(cancelledLabel);
                            } else {
                                Label noAction = new Label("—");
                                noAction.setFont(Font.font("Segoe UI", 12));
                                noAction.setStyle("-fx-text-fill: #cbd5e1;");
                                setGraphic(noAction);
                            }
                        }
                    }
                });
            }
            
            tbl.getColumns().add(c);
        }
        // Reloadable data loader (used by initial load + auto-refresh Timeline)
        int empIdResolved;
        try {
            empIdResolved = (int) Long.parseLong(d.currentUser.getUsername());
        } catch (NumberFormatException ex) {
            Label errorLabel = new Label("Error: Invalid employee ID format.");
            errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 14px;");
            tbl.setPlaceholder(errorLabel);
            empIdResolved = -1;
        }
        final int empId = empIdResolved;

        Runnable loadData = () -> {
            if (empId < 0) return;
            tbl.getItems().clear();
            try {
                // Route through service layer instead of direct SQL
                List<LeaveRequest> leaveHistory =
                    LeaveManagementService.getInstance().getEmployeeLeaveHistory(
                        String.valueOf(empId));
                for (LeaveRequest lr : leaveHistory) {
                    String attachDisplay = (lr.getAttachmentPath() != null && !lr.getAttachmentPath().isEmpty())
                        ? new java.io.File(lr.getAttachmentPath()).getName()
                        : "None";
                    tbl.getItems().add(new String[]{
                        lr.getLeaveType() != null ? lr.getLeaveType().getDisplayName() : "",
                        lr.getStartDate() != null ? lr.getStartDate().toString() : "",
                        lr.getEndDate() != null ? lr.getEndDate().toString() : "",
                        String.valueOf((int) lr.getDaysRequested()),
                        lr.getStatus() != null ? lr.getStatus().getDisplayName() : "",
                        attachDisplay,
                        lr.getSubmittedAt() != null ? lr.getSubmittedAt().toString().replace("T", " ") : "",
                        lr.getRequestId() != null ? String.valueOf(lr.getRequestId()) : ""
                    });
                }
                if (tbl.getItems().isEmpty()) {
                    VBox emptyState = new VBox(12);
                    emptyState.setAlignment(Pos.CENTER);
                    emptyState.setPadding(new Insets(40));
                    ImageView emptyIcon = AppIcons.CLIPBOARD.toImageView(48);
                    Label emptyTitle = new Label("No Leave Requests Yet");
                    emptyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
                    emptyTitle.setStyle("-fx-text-fill: #475569;");
                    Label emptyMessage = new Label("Click the 'Request Leave' button above to submit your first leave request.");
                    emptyMessage.setFont(Font.font("Segoe UI", 13));
                    emptyMessage.setStyle("-fx-text-fill: #94a3b8;");
                    emptyMessage.setWrapText(true);
                    emptyMessage.setMaxWidth(300);
                    emptyMessage.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
                    emptyState.getChildren().addAll(emptyIcon, emptyTitle, emptyMessage);
                    tbl.setPlaceholder(emptyState);
                }
            } catch (Exception ex) {
                log.error("ERROR loading leave history: " + ex.getMessage());
                Label errorLabel = new Label("Unable to load leave history.\nPlease try again later.");
                errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 14px;");
                tbl.setPlaceholder(errorLabel);
            }
        };
        loadData.run();

        tableContainer.getChildren().add(tbl);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        layout.getChildren().addAll(headerRow, tableContainer);
        VBox.setVgrow(tableContainer, Priority.ALWAYS);

        // Auto-refresh every 10 s so employee sees HR approval/rejection without manual refresh
        timerHolder[0] = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(10),
                ae -> Platform.runLater(loadData)));
        timerHolder[0].setCycleCount(javafx.animation.Animation.INDEFINITE);
        timerHolder[0].play();

        d.navigateInCurrentTab(layout);
    }

    void cancelLeaveRequest(String[] rowData) {
        String requestId = rowData[7]; // request_id is now at index 7
        String leaveType = rowData[0];
        String startDateStr = rowData[1];
        String status = rowData[4];
        
        // Validate cancellation before proceeding
        try {
            LocalDate startDate = LocalDate.parse(startDateStr);
            com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult validation = 
                com.motorph.payroll.validation.LeaveRequestValidator.validateCancellation(startDate, status);
            
            if (!validation.isValid()) {
                d.showAlert("Cannot Cancel", validation.getErrorMessage());
                return;
            }
        } catch (Exception ex) {
            d.showAlert("Error", "Invalid date format. Cannot process cancellation.");
            return;
        }
        
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Cancel Leave Request");
        confirmAlert.setHeaderText("Are you sure you want to cancel this leave request?");
        confirmAlert.setContentText(
            "Leave Type: " + leaveType + "\n" +
            "Start Date: " + startDateStr + "\n\n" +
            "This action cannot be undone."
        );
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Route cancellation through the service layer so both leave_balance tables
                    // and the audit log are updated consistently.
                    com.motorph.payroll.model.leave.ApprovalResult result =
                        LeaveManagementService.getInstance().cancelLeave(
                            Long.parseLong(requestId), d.currentUser.getFullName());

                    if (result.isSuccess()) {
                        // Write audit log entry (best-effort; service layer does not own this table)
                        try {
                            com.motorph.payroll.service.DashboardDataService.logLeaveAuditEntry(
                                Integer.parseInt(requestId), d.currentUser.getFullName(), status, "Cancelled");
                        } catch (Exception auditEx) {
                            log.error("WARNING: Failed to log cancellation in audit trail: " + auditEx.getMessage());
                        }

                        refreshLeaveBalanceDisplay();
                        d.showAlert("Success", "Leave request cancelled successfully.");
                        d.addTransactionToHistory("Leave Request Cancelled");
                        refreshLeaveStatusDisplay();
                        Platform.runLater(() -> showLeaveStatusHistory());
                    } else {
                        d.showAlert("Error", "Failed to cancel leave request: " + result.getMessage());
                    }
                } catch (Exception ex) {
                    log.error("ERROR cancelling leave: " + ex.getMessage());
                    log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                    d.showAlert("Error", "An unexpected error occurred: " + ex.getMessage());
                }
            }
        });
    }

    void refreshLeaveBalanceDisplay() {
        try {
            LeaveBalanceData newBalance = getCurrentEmployeeLeaveBalance();
            if (d.leaveBalanceMiniLabel != null) {
                Platform.runLater(() ->
                    d.leaveBalanceMiniLabel.setText(String.format("%.0f days", newBalance.getTotalBalance()))
                );
            }
        } catch (Exception e) {
            log.error("Error refreshing leave balance display: " + e.getMessage());
        }
    }

    void refreshLeaveStatusDisplay() {
        try {
            String[] info = getLatestLeaveStatusInfo();
            if (d.leaveStatusMiniLabel != null) {
                Platform.runLater(() -> {
                    d.leaveStatusMiniLabel.setText(info[0]);
                    d.leaveStatusMiniLabel.setTextFill(Color.web(info[1]));
                });
            }
        } catch (Exception e) {
            log.error("Error refreshing leave status display: " + e.getMessage());
        }
    }

    LeaveBalanceData getCurrentEmployeeLeaveBalance() {
        double[] bal = com.motorph.payroll.service.DashboardDataService
            .getEmployeeLeaveBalance(d.currentUser.getEmployeeId());
        return new LeaveBalanceData(bal[0], bal[1], bal[2]);
    }

    void showLeaveBalanceDetails() {
        Stage leaveStage = new Stage();
        leaveStage.setTitle("Leave Balance Details - MotorPH");
        leaveStage.initStyle(StageStyle.DECORATED); // no modality: enables OS minimize button
        leaveStage.setResizable(false);

        VBox mainContainer = new VBox(12);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #f8fafc;");

        // Header
        Label headerLabel = new Label("Leave Balance Details");
        headerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        headerLabel.setTextFill(Color.web("#0f172a"));

        // Employee info
        Label employeeLabel = new Label("Employee: " + d.currentUser.getFullName());
        employeeLabel.setFont(Font.font("Segoe UI", 14));
        employeeLabel.setTextFill(Color.web("#64748b"));

        // Add spacing before leave cards
        VBox.setMargin(employeeLabel, new Insets(0, 0, 25, 0)); // 25px bottom margin

        // Get actual leave balance from database
        LeaveBalanceData balance = getCurrentEmployeeLeaveBalance();

        // Leave balance cards
        HBox leaveCardsContainer = new HBox(20);
        leaveCardsContainer.setAlignment(Pos.CENTER);

        // Sick Leave Card
        VBox sickLeaveCard = d.createLeaveBalanceCard("Sick Leave", String.format("%.0f days", balance.sickLeave), "#ef4444", AppIcons.PROFILE);
        if (balance.sickLeave > 0) {
            Label sickHint = new Label("Quick Apply \u2192");
            sickHint.setFont(Font.font("Segoe UI", 11));
            sickHint.setTextFill(Color.web("#ef4444"));
            sickLeaveCard.getChildren().add(sickHint);
            sickLeaveCard.setCursor(javafx.scene.Cursor.HAND);
            sickLeaveCard.setOnMouseEntered(e -> sickLeaveCard.setStyle(
                "-fx-background-color: #fff5f5; -fx-background-radius: 10; " +
                "-fx-border-color: #ef4444; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(239,68,68,0.3), 12, 0, 0, 4);"));
            sickLeaveCard.setOnMouseExited(e -> sickLeaveCard.setStyle(
                "-fx-background-color: white; -fx-background-radius: 10; " +
                "-fx-border-color: #ef444420; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"));
            sickLeaveCard.setOnMouseClicked(e -> {
                leaveStage.close();
                openLeaveRequest("Sick Leave");
            });
        } else {
            Label noBalanceHint = new Label("No balance available");
            noBalanceHint.setFont(Font.font("Segoe UI", 11));
            noBalanceHint.setTextFill(Color.web("#94a3b8"));
            sickLeaveCard.getChildren().add(noBalanceHint);
            sickLeaveCard.setOpacity(0.5);
            sickLeaveCard.setCursor(javafx.scene.Cursor.DEFAULT);
        }

        // Vacation Leave Card
        VBox vacationLeaveCard = d.createLeaveBalanceCard("Vacation Leave", String.format("%.0f days", balance.vacationLeave), "#3b82f6", AppIcons.LEAVE);
        if (balance.vacationLeave > 0) {
            Label vacHint = new Label("Quick Apply \u2192");
            vacHint.setFont(Font.font("Segoe UI", 11));
            vacHint.setTextFill(Color.web("#3b82f6"));
            vacationLeaveCard.getChildren().add(vacHint);
            vacationLeaveCard.setCursor(javafx.scene.Cursor.HAND);
            vacationLeaveCard.setOnMouseEntered(e -> vacationLeaveCard.setStyle(
                "-fx-background-color: #eff6ff; -fx-background-radius: 10; " +
                "-fx-border-color: #3b82f6; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(59,130,246,0.3), 12, 0, 0, 4);"));
            vacationLeaveCard.setOnMouseExited(e -> vacationLeaveCard.setStyle(
                "-fx-background-color: white; -fx-background-radius: 10; " +
                "-fx-border-color: #3b82f620; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"));
            vacationLeaveCard.setOnMouseClicked(e -> {
                leaveStage.close();
                openLeaveRequest("Vacation Leave");
            });
        } else {
            Label noBalanceHint = new Label("No balance available");
            noBalanceHint.setFont(Font.font("Segoe UI", 11));
            noBalanceHint.setTextFill(Color.web("#94a3b8"));
            vacationLeaveCard.getChildren().add(noBalanceHint);
            vacationLeaveCard.setOpacity(0.5);
            vacationLeaveCard.setCursor(javafx.scene.Cursor.DEFAULT);
        }

        leaveCardsContainer.getChildren().addAll(sickLeaveCard, vacationLeaveCard);

        // Add spacing after leave cards
        VBox.setMargin(leaveCardsContainer, new Insets(0, 0, 30, 0)); // 30px bottom margin

        // Summary section
        VBox summarySection = new VBox(15);
        summarySection.setPadding(new Insets(20));
        summarySection.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-width: 1;");

        Label summaryLabel = new Label("Leave Summary");
        summaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        summaryLabel.setTextFill(Color.web("#0f172a"));

        Label totalLeaveLabel = new Label(String.format("Total Leave Balance: %.0f days", balance.getTotalBalance()));
        totalLeaveLabel.setFont(Font.font("Segoe UI", 14));
        totalLeaveLabel.setTextFill(Color.web("#64748b"));

        Label yearLabel = new Label("Year: 2026");
        yearLabel.setFont(Font.font("Segoe UI", 12));
        yearLabel.setTextFill(Color.web("#94a3b8"));

        summarySection.getChildren().addAll(summaryLabel, totalLeaveLabel, yearLabel);

        // Close button
        Button closeButton = new Button("Close");
        closeButton.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 10 20;");
        closeButton.setOnAction(e -> leaveStage.close());

        mainContainer.getChildren().addAll(headerLabel, employeeLabel, leaveCardsContainer, summarySection, closeButton);

        Scene scene = new Scene(mainContainer, 500, 520);
        leaveStage.setScene(scene);
        leaveStage.centerOnScreen();
        leaveStage.show();
    }

    void openLatestPayslip() {
        try {
            PayslipView payslipView = new PayslipView();
            payslipView.setEmployeeId(d.currentUser.getUsername());
            
            // Refresh payslip data to ensure latest is shown
            payslipView.refreshPayslipData();
            
            // Create a d.stage for the latest payslip
            Stage payslipStage = new Stage();
            payslipStage.setTitle("Latest Payslip - MotorPH");
            payslipStage.setScene(new Scene(payslipView.createContent(), 900, 700));
            payslipStage.show();
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Latest Payslip: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openPayslipView() {
        try {
            PayslipView payslipView = new PayslipView();
            payslipView.setEmployeeId(d.currentUser.getUsername());
            
            Stage payslipStage = new Stage();
            payslipStage.setTitle("My Payslips - MotorPH");
            payslipStage.setScene(new Scene(payslipView.createContent(), 800, 600));
            payslipStage.show();
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Payslips: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openLeaveRequest() {
        openLeaveRequest(null); // null: ComboBox is visible and selectable
    }

    void openLeaveRequest(String preselectedType) {
        try {
            boolean isQuickApply = preselectedType != null;

            // Accent colour: red for Sick, blue for Vacation, teal otherwise
            String accentColor = "Sick Leave".equals(preselectedType)     ? "#ef4444"
                               : "Vacation Leave".equals(preselectedType) ? "#3b82f6"
                               : "#008080";

            Stage leaveStage = new Stage();
            leaveStage.initOwner(d.stage);              // ensures the window appears in front on Windows
            leaveStage.initStyle(StageStyle.DECORATED); // no modality: enables OS minimize button
            leaveStage.setTitle(isQuickApply
                ? "Quick Apply – " + preselectedType + " - MotorPH"
                : "Leave Request - MotorPH");
            leaveStage.setWidth(500);
            leaveStage.setHeight(isQuickApply ? 570 : 610);
            leaveStage.setResizable(false);

            VBox layout = new VBox(10);
            layout.setPadding(new Insets(18));
            layout.setStyle("-fx-background-color: #f8f9fa;");

            Label titleLabel = new Label(isQuickApply
                ? "Quick Apply – " + preselectedType
                : "Submit Leave Request");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            Label employeeInfo = new Label(
                "Employee: " + d.currentUser.getFullName() +
                " (ID: " + d.currentUser.getUsername() + ")");
            employeeInfo.setFont(Font.font("Segoe UI", 13));
            employeeInfo.setTextFill(Color.web("#6c757d"));

            Label typeLabel = new Label("Leave Type:");
            typeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

            // When preselectedType is non-null: show locked badge; otherwise show selectable ComboBox
            final ComboBox<String>[] comboRef = new ComboBox[1]; // used in submit handler
            javafx.scene.Node leaveTypeControl;

            if (isQuickApply) {
                // Locked, read-only badge for quick-apply path
                Label badge = new Label(preselectedType);
                badge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
                badge.setTextFill(Color.web("white"));
                badge.setPadding(new Insets(7, 16, 7, 16));
                badge.setStyle(
                    "-fx-background-color: " + accentColor + "; " +
                    "-fx-background-radius: 6;");

                Label lockNote = new Label("Leave type is locked to the selected category");
                lockNote.setFont(Font.font("Segoe UI", 11));
                lockNote.setTextFill(Color.web("#94a3b8"));

                VBox badgeBox = new VBox(4, badge, lockNote);
                leaveTypeControl = badgeBox;
            } else {
                // Standard path: selectable ComboBox
                ComboBox<String> combo = new ComboBox<>();
                combo.getItems().addAll(
                    "Sick Leave", "Vacation Leave",
                    "Emergency Leave", "Maternity Leave", "Paternity Leave", "Personal Leave");
                combo.setPromptText("Select leave type");
                combo.setPrefWidth(300);
                final LeaveBalanceData leaveBalance2 = getCurrentEmployeeLeaveBalance();
                combo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                    if ("Emergency Leave".equals(newVal) || "Maternity Leave".equals(newVal)
                            || "Paternity Leave".equals(newVal) || "Personal Leave".equals(newVal)) {
                        d.showAlert("Not Available", "Additional leave not implemented yet. This is for AOOP.");
                        combo.getSelectionModel().clearSelection();
                    } else if ("Sick Leave".equals(newVal) && leaveBalance2.sickLeave <= 0) {
                        d.showAlert("No Balance", "You have zero remaining sick leave balance.");
                        combo.getSelectionModel().clearSelection();
                    } else if ("Vacation Leave".equals(newVal) && leaveBalance2.vacationLeave <= 0) {
                        d.showAlert("No Balance", "You have zero remaining vacation leave balance.");
                        combo.getSelectionModel().clearSelection();
                    }
                });
                comboRef[0] = combo;
                leaveTypeControl = combo;
            }

            Label startDateLabel = new Label("Start Date:");
            startDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            TextField startDatePicker = new TextField();
            startDatePicker.setEditable(false);
            startDatePicker.setPromptText("MM/DD/YYYY");
            startDatePicker.setPrefWidth(255);
            Button startCalBtn3 = new Button("", AppIcons.CALENDAR.toImageView(16));
            startCalBtn3.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
            startCalBtn3.setOnAction(e -> d.showCustomDatePicker(startDatePicker, startCalBtn3.getScene().getWindow()));
            HBox startDateBox = new HBox(5, startDatePicker, startCalBtn3);

            Label endDateLabel = new Label("End Date:");
            endDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            TextField endDatePicker = new TextField();
            endDatePicker.setEditable(false);
            endDatePicker.setPromptText("MM/DD/YYYY");
            endDatePicker.setPrefWidth(255);
            Button endCalBtn3 = new Button("", AppIcons.CALENDAR.toImageView(16));
            endCalBtn3.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
            endCalBtn3.setOnAction(e -> d.showCustomDatePicker(endDatePicker, endCalBtn3.getScene().getWindow()));
            HBox endDateBox = new HBox(5, endDatePicker, endCalBtn3);

            Label reasonLabel = new Label("Reason for Leave:");
            reasonLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            TextArea reasonTextArea = new TextArea();
            reasonTextArea.setPromptText("Please provide details about your leave request...");
            reasonTextArea.setPrefRowCount(3);
            reasonTextArea.setPrefWidth(300);
            reasonTextArea.setWrapText(true);

            Label uploadLabel = new Label("Supporting Documents:");
            uploadLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

            Label selectedFileLabel = new Label("No file selected");
            selectedFileLabel.setFont(Font.font("Segoe UI", 12));
            selectedFileLabel.setTextFill(Color.web("#6c757d"));
            selectedFileLabel.setWrapText(true);
            selectedFileLabel.setMaxWidth(300);

            final File[] selectedFile = new File[1];

            Button uploadBtn = new Button("Attach File");
            uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;");
            uploadBtn.setOnMouseEntered(e -> uploadBtn.setStyle("-fx-background-color: #138496; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
            uploadBtn.setOnMouseExited(e -> uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
            uploadBtn.setOnAction(e -> {
                FileChooser fileChooser = new FileChooser();
                fileChooser.setTitle("Select Supporting Document");
                fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
                    new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"),
                    new FileChooser.ExtensionFilter("All Files", "*.*")
                );
                File file = fileChooser.showOpenDialog(leaveStage);
                if (file != null) {
                    selectedFile[0] = file;
                    selectedFileLabel.setText(file.getName());
                    selectedFileLabel.setTextFill(Color.web("#28a745"));
                }
            });

            HBox uploadBox = new HBox(10);
            uploadBox.setAlignment(Pos.CENTER_LEFT);
            uploadBox.getChildren().addAll(uploadBtn, selectedFileLabel);

            Button submitBtn = new Button("Submit Request");
            submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            submitBtn.setOnMouseEntered(e -> submitBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            submitBtn.setOnMouseExited(e -> submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            Button cancelBtn = new Button("Cancel");
            cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle("-fx-background-color: #5a6268; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            submitBtn.setOnAction(e -> {
                // Resolve leave type: pre-filled (locked) OR from ComboBox
                String leaveType = isQuickApply
                    ? preselectedType
                    : (comboRef[0] != null ? comboRef[0].getSelectionModel().getSelectedItem() : null);

                LocalDate startDate = d.parseDateField(startDatePicker);
                LocalDate endDate   = d.parseDateField(endDatePicker);
                String reason       = reasonTextArea.getText().trim();

                // Validate the leave request fields
                com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult validation = 
                    com.motorph.payroll.validation.LeaveRequestValidator.validateLeaveRequest(
                        leaveType, startDate, endDate, reason
                    );
                
                if (!validation.isValid()) {
                    d.showAlert("Validation Error", validation.getErrorMessage());
                    return;
                }
                
                // Show warnings if any
                if (!validation.getWarnings().isEmpty()) {
                    Alert warningAlert = new Alert(Alert.AlertType.WARNING);
                    warningAlert.setTitle("Please Review");
                    warningAlert.setHeaderText("Please note the following:");
                    warningAlert.setContentText(validation.getWarningMessage() + "\n\nDo you want to continue?");
                    warningAlert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
                    
                    if (warningAlert.showAndWait().orElse(ButtonType.NO) == ButtonType.NO) {
                        return;
                    }
                }
                
                // Validate attachment if provided
                if (selectedFile[0] != null) {
                    com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult attachmentValidation = 
                        com.motorph.payroll.validation.LeaveRequestValidator.validateAttachment(selectedFile[0].getName());
                    
                    if (!attachmentValidation.isValid()) {
                        d.showAlert("Attachment Error", attachmentValidation.getErrorMessage());
                        return;
                    }
                }

                long daysRequested = d.calculateBusinessDays(startDate, endDate);

                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirm Leave Request");
                confirm.setHeaderText("Submit Leave Request?");
                String fileAttachment = selectedFile[0] != null
                    ? "\nAttached: " + selectedFile[0].getName() : "";
                confirm.setContentText(String.format(
                    "Leave Type: %s%nDuration: %d day(s)%nFrom: %s%nTo: %s%s%n%nProceed with submission?",
                    leaveType, daysRequested, startDate, endDate, fileAttachment));

                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        LeaveType leaveTypeEnum =
                            LeaveType.fromDisplayName(leaveType);
                        com.motorph.payroll.model.leave.LeaveRequestResult result =
                            com.motorph.payroll.service.LeaveManagementService.getInstance().applyForLeave(
                                d.currentUser.getUsername(), d.currentUser.getFullName(),
                                leaveTypeEnum, startDate, endDate,
                                (double) daysRequested, reason,
                                selectedFile[0] != null ? selectedFile[0].getName() : null
                            );
                        if (!result.isSuccess()) {
                            d.showAlert("Error", result.getMessage());
                            return;
                        }
                        d.addTransactionToHistory("Leave Request Submitted");
                        d.showAlert("Success", String.format(
                            "Leave request submitted!%n%nType: %s%nDays: %d%nFrom: %s%nTo: %s%n%nStatus: Sent — awaiting HR review.",
                            leaveType, daysRequested, startDate, endDate));
                        leaveStage.close();
                        
                        // Auto-refresh leave history to show the new request immediately
                        Platform.runLater(() -> {
                            try {
                                showLeaveStatusHistory();
                            } catch (Exception refreshEx) {
                                log.error("WARNING: Failed to auto-refresh leave history: " + refreshEx.getMessage());
                            }
                        });
                    }
                });
            });

            cancelBtn.setOnAction(e -> leaveStage.close());

            HBox buttonBox = new HBox(15);
            buttonBox.setAlignment(Pos.CENTER_RIGHT);
            buttonBox.setPadding(new Insets(10, 0, 0, 0));
            buttonBox.getChildren().addAll(cancelBtn, submitBtn);

            layout.getChildren().addAll(
                titleLabel,
                employeeInfo,
                new Separator(),
                typeLabel, leaveTypeControl,
                startDateLabel, startDateBox,
                endDateLabel, endDateBox,
                reasonLabel, reasonTextArea,
                uploadLabel, uploadBox,
                buttonBox);

            Scene scene = new Scene(layout);
            leaveStage.setScene(scene);
            leaveStage.show();

        } catch (Exception e) {
            d.showAlert("Error", "Could not open Leave Request form: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void openAttendanceView() {
        try {
            // Ensure the DB table has the unique key and extra columns
            d.schemaMigrator.ensureAttendanceUniqueConstraint();

            // No owner / modality: required so Windows enables the minimize button
            Stage attendanceStage = new Stage();
            attendanceStage.initStyle(javafx.stage.StageStyle.DECORATED);
            attendanceStage.setTitle("Attendance - MotorPH");
            attendanceStage.setWidth(900);
            attendanceStage.setHeight(840);
            attendanceStage.setResizable(false);

            VBox layout = new VBox(15);
            layout.setPadding(new Insets(25));
            layout.setAlignment(Pos.TOP_CENTER);
            layout.setStyle("-fx-background-color: linear-gradient(to bottom, #f8f9fa, #e9ecef);");

            Label titleLabel = new Label("Attendance Tracking");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            Label dateTimeLabel = new Label();
            dateTimeLabel.setFont(Font.font("Segoe UI", 13));
            dateTimeLabel.setTextFill(Color.web("#008080"));

            Label statusLabel = new Label("Status: Not Clocked In");
            statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
            statusLabel.setTextFill(Color.web("#dc3545"));

            Label durationLabel = new Label("Session: 00:00:00");
            durationLabel.setFont(Font.font("Segoe UI", 16));
            durationLabel.setTextFill(Color.web("#495057"));

            Label overbreakLabel = new Label("");
            overbreakLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            overbreakLabel.setTextFill(Color.web("#dc3545"));
            overbreakLabel.setWrapText(true);

            Label lunchTimerLabel = new Label("");
            lunchTimerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

            Separator separator = new Separator();
            separator.setStyle("-fx-background-color: #dee2e6;");
            VBox.setMargin(separator, new Insets(8, 0, 8, 0));

            HBox buttonContainer = new HBox(20);
            buttonContainer.setAlignment(Pos.CENTER);
            buttonContainer.setPadding(new Insets(20));
            buttonContainer.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);");

            Button clockInBtn = new Button("Clock In");
            clockInBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            clockInBtn.setPrefWidth(150);
            clockInBtn.setPrefHeight(45);
            clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-background-radius: 8;");

            Button clockOutBtn = new Button("Clock Out");
            clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            clockOutBtn.setPrefWidth(150);
            clockOutBtn.setPrefHeight(45);
            clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-background-radius: 8;");
            clockOutBtn.setDisable(true);

            Button lunchBtn = new Button("Start Lunch");
            lunchBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            lunchBtn.setPrefWidth(150);
            lunchBtn.setPrefHeight(45);
            lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
            lunchBtn.setDisable(true);

            buttonContainer.getChildren().addAll(clockInBtn, lunchBtn, clockOutBtn);

            GridPane recordBox = new GridPane();
            recordBox.setPadding(new Insets(15));
            recordBox.setHgap(15);
            recordBox.setVgap(12);
            recordBox.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8;");
            recordBox.setMaxWidth(800);

            Label recordTitle = new Label("Today's Record");
            recordTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            recordTitle.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(recordTitle, 0, 0, 4, 1);

            Label clockInLabel = new Label("Clock In:");
            clockInLabel.setFont(Font.font("Segoe UI", 13));
            clockInLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(clockInLabel, 0, 1);

            Label clockInRecord = new Label("00:00:00");
            clockInRecord.setFont(Font.font("Consolas", 13));
            clockInRecord.setTextFill(Color.web("#28a745"));
            GridPane.setConstraints(clockInRecord, 1, 1);

            Label spacerLabel = new Label("               ");
            GridPane.setConstraints(spacerLabel, 2, 1);

            Label lunchStartLabel = new Label("Lunch Start:");
            lunchStartLabel.setFont(Font.font("Segoe UI", 13));
            lunchStartLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(lunchStartLabel, 3, 1);

            Label lunchStartRecord = new Label("00:00:00");
            lunchStartRecord.setFont(Font.font("Consolas", 13));
            lunchStartRecord.setTextFill(Color.web("#ffc107"));
            GridPane.setConstraints(lunchStartRecord, 4, 1);

            Label clockOutLabel = new Label("Clock Out:");
            clockOutLabel.setFont(Font.font("Segoe UI", 13));
            clockOutLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(clockOutLabel, 0, 2);

            Label clockOutRecord = new Label("00:00:00");
            clockOutRecord.setFont(Font.font("Consolas", 13));
            clockOutRecord.setTextFill(Color.web("#dc3545"));
            GridPane.setConstraints(clockOutRecord, 1, 2);

            Label lunchEndLabel = new Label("Lunch End:");
            lunchEndLabel.setFont(Font.font("Segoe UI", 13));
            lunchEndLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(lunchEndLabel, 3, 2);

            Label lunchEndRecord = new Label("00:00:00");
            lunchEndRecord.setFont(Font.font("Consolas", 13));
            lunchEndRecord.setTextFill(Color.web("#17a2b8"));
            GridPane.setConstraints(lunchEndRecord, 4, 2);

            Label overbreakLabelRow = new Label("Overbreak:");
            overbreakLabelRow.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            overbreakLabelRow.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(overbreakLabelRow, 0, 3);

            Label overbreakRecord = new Label("00:00:00");
            overbreakRecord.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
            overbreakRecord.setTextFill(Color.web("#dc3545"));
            GridPane.setConstraints(overbreakRecord, 1, 3);

            recordBox.getChildren().addAll(recordTitle,
                clockInLabel, clockInRecord, spacerLabel, lunchStartLabel, lunchStartRecord,
                clockOutLabel, clockOutRecord, lunchEndLabel, lunchEndRecord,
                overbreakLabelRow, overbreakRecord);

            // String[10]: [0]=Date display, [1]=In (12-hr), [2]=Lunch, [3]=Out (12-hr),
            //             [4]=Net Hrs, [5]=OT Hrs, [6]=Late (HH:MM:SS), [7]=Overbreak,
            //             [8]=Status, [9]=Raw ISO date
            Label historyTitle = new Label("Attendance History  (double-click Late / Overtime rows to add a note)");
            historyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            historyTitle.setTextFill(Color.web("#495057"));
            VBox.setMargin(historyTitle, new Insets(10, 0, 4, 0));

            TableView<String[]> historyTable = new TableView<>();
            historyTable.setPrefHeight(220);
            historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            // Remove the blue focus ring (looks unprofessional)
            historyTable.setStyle(
                "-fx-border-color: #dee2e6; -fx-border-radius: 5; " +
                "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");

            TableColumn<String[], String> dateCol = new TableColumn<>("Date");
            dateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
            dateCol.setPrefWidth(95);

            TableColumn<String[], String> inCol = new TableColumn<>("In");
            inCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
            inCol.setPrefWidth(88);

            TableColumn<String[], String> lunchCol = new TableColumn<>("Lunch");
            lunchCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
            lunchCol.setPrefWidth(50);

            TableColumn<String[], String> outCol = new TableColumn<>("Out");
            outCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
            outCol.setPrefWidth(88);

            TableColumn<String[], String> hoursCol = new TableColumn<>("Net Hrs");
            hoursCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
            hoursCol.setPrefWidth(55);

            TableColumn<String[], String> otCol = new TableColumn<>("OT Hrs");
            otCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
            otCol.setPrefWidth(55);

            // Late duration column: HH:MM:SS (how far past 08:00:00 the employee clocked in)
            TableColumn<String[], String> lateCol = new TableColumn<>("Late");
            lateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
            lateCol.setPrefWidth(62);
            lateCol.setCellFactory(col -> new TableCell<String[], String>() {
                @Override protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null || "--".equals(item)) { setText(null); setStyle(""); }
                    else { setText(item); setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;"); }
                }
            });

            TableColumn<String[], String> overbreakCol = new TableColumn<>("Overbreak");
            overbreakCol.setCellValueFactory(d -> { String[] r = d.getValue(); if (r.length <= 7) { log.error("SHORT ROW[overbreakCol] len=" + r.length + " row=" + java.util.Arrays.toString(r)); return new javafx.beans.property.SimpleStringProperty(""); } return new javafx.beans.property.SimpleStringProperty(r[7]); });
            overbreakCol.setPrefWidth(68);

            // Status column: index [8], colour-coded, no Undertime
            TableColumn<String[], String> statusCol = new TableColumn<>("Status");
            statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));
            statusCol.setPrefWidth(105);
            statusCol.setCellFactory(col -> new TableCell<String[], String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if (item.contains("Late") && (item.contains("Overtime") || item.contains("OT"))) {
                            setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;"); // red (late takes priority)
                        } else if (item.contains("Late")) {
                            setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;");
                        } else if (item.contains("Overtime") || item.contains("OT")) {
                            setStyle("-fx-text-fill: #0ea5e9; -fx-font-weight: bold;"); // sky blue
                        } else if (item.contains("Complete")) {
                            setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
                        } else {
                            setStyle("-fx-text-fill: #6c757d;");
                        }
                    }
                }
            });

            historyTable.getColumns().addAll(dateCol, inCol, lunchCol, outCol, hoursCol, otCol, lateCol, overbreakCol, statusCol);

            String empId = d.currentUser.getEmployeeId();
            LocalDate today = LocalDate.now();
            List<Map<String, Object>> dbHistory = d.attendanceDAO.getAttendanceHistory(empId, 30);
            for (Map<String, Object> row : dbHistory) {
                try {
                    historyTable.getItems().add(attendanceDbRowToDisplay(row));
                } catch (Exception rowEx) {
                    log.error("attendanceDbRowToDisplay error (row skipped): " + rowEx.getMessage());
                    log.error("Error in " + getClass().getSimpleName() + ": " + rowEx.getMessage());
                }
            }
            if (historyTable.getItems().isEmpty()) {
                // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
                historyTable.getItems().add(new String[]{
                    today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                    "--", "--", "--", "--", "--", "--", "--", "No entries yet", today.toString()
                });
            }

            final LocalTime[] clockInTime    = new LocalTime[1];
            final LocalTime[] clockOutTime   = new LocalTime[1];
            final LocalTime[] lunchStartTime = new LocalTime[1];
            final LocalTime[] lunchEndTime   = new LocalTime[1];
            final boolean[]   isOnLunch      = {false};
            final boolean[]   isClockedIn    = {false};
            final Duration[]  overbreakDuration = {Duration.ZERO};

            final long      STD_LUNCH_MIN = 60L;
            final LocalTime STD_START     = LocalTime.of(8, 0, 0);

            for (Map<String, Object> row : dbHistory) {
                LocalDate rowSqlDate = (LocalDate) row.get("date");
                if (rowSqlDate == null || !rowSqlDate.equals(today)) continue;

                LocalTime dbIn         = (LocalTime) row.get("time_in");
                LocalTime dbOut        = (LocalTime) row.get("time_out");
                LocalTime dbLunchStart = (LocalTime) row.get("break_out");
                LocalTime dbLunchEnd   = (LocalTime) row.get("break_in");
                LocalTime dbOverbreak  = (LocalTime) row.get("over_break");

                final DateTimeFormatter R12H = DateTimeFormatter.ofPattern("hh:mm:ss a");
                if (dbIn != null) {
                    clockInTime[0] = dbIn;
                    isClockedIn[0] = true;
                    clockInRecord.setText(clockInTime[0].format(R12H));
                    clockInBtn.setDisable(true);
                    clockOutBtn.setDisable(false);
                    lunchBtn.setDisable(false);
                    boolean isLate = clockInTime[0].isAfter(STD_START);
                    statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
                    statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));
                }
                if (dbLunchStart != null) {
                    lunchStartTime[0] = dbLunchStart;
                    lunchStartRecord.setText(lunchStartTime[0].format(R12H));
                }
                if (dbLunchEnd != null) {
                    lunchEndTime[0] = dbLunchEnd;
                    lunchEndRecord.setText(lunchEndTime[0].format(R12H));
                    if (dbOverbreak != null) {
                        Duration ob = Duration.between(LocalTime.MIDNIGHT, dbOverbreak);
                        overbreakDuration[0] = ob;
                        if (ob.toMinutes() > 0) {
                            overbreakRecord.setText(String.format("%02d:%02d:%02d",
                                ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
                        }
                    }
                }
                if (dbOut != null) {
                    clockOutTime[0] = dbOut;
                    clockOutRecord.setText(clockOutTime[0].format(R12H));
                    clockOutBtn.setDisable(true);
                    lunchBtn.setDisable(true);
                    statusLabel.setText("Status: Clocked Out");
                    statusLabel.setTextFill(Color.web("#6c757d"));
                }
                break;
            }

            // Mandatory lunch rule: always deduct at least STD_LUNCH_MIN even if
            // employee returns early; the "missing" minutes are NOT working time.
            javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                    dateTimeLabel.setText(java.time.LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy - hh:mm:ss a")));

                    if (isClockedIn[0] && clockOutTime[0] == null) {
                        LocalTime nowTime = LocalTime.now();
                        Duration session  = Duration.between(clockInTime[0], nowTime);

                        // Completed lunch: deduct max(actual, 60 min mandatory)
                        long completedLunchMin = 0L;
                        if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                            long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                            completedLunchMin = Math.max(actual, STD_LUNCH_MIN);
                        }
                        Duration net = session.minusMinutes(completedLunchMin);
                        if (net.isNegative()) net = Duration.ZERO;

                        // Live lunch timer while on break
                        if (isOnLunch[0]) {
                            Duration liveL = Duration.between(lunchStartTime[0], nowTime);
                            long lunchMin  = liveL.toMinutes();
                            long remaining = STD_LUNCH_MIN - lunchMin;
                            if (remaining > 0) {
                                lunchTimerLabel.setText(String.format(
                                    "🍽 LUNCH: %02d:%02d:%02d (%d min remaining)",
                                    liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), remaining));
                                lunchTimerLabel.setTextFill(Color.web("#17a2b8"));
                            } else {
                                lunchTimerLabel.setText(String.format(
                                    "⚠ OVERBREAK: %02d:%02d:%02d (%d min over limit)",
                                    liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), -remaining));
                                lunchTimerLabel.setTextFill(Color.web("#dc3545"));
                            }
                        } else {
                            lunchTimerLabel.setText("");
                        }

                        // Overbreak warning banner (after lunch ends)
                        if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                            long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                            if (actual > STD_LUNCH_MIN) {
                                overbreakLabel.setText(String.format(
                                    "⚠ OVERBREAK DEDUCTED: %d min from working hours", actual - STD_LUNCH_MIN));
                                overbreakLabel.setTextFill(Color.web("#dc3545"));
                            } else {
                                overbreakLabel.setText("");
                            }
                        }

                        durationLabel.setText(String.format("Session: %02d:%02d:%02d",
                            net.toHours(), net.toMinutesPart(), net.toSecondsPart()));
                    }
                })
            );
            timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
            timeline.play();

            clockInBtn.setOnAction(e -> {
                clockInTime[0] = LocalTime.now();
                isClockedIn[0] = true;
                final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
                String timeStr = clockInTime[0].format(FMT12);
                clockInRecord.setText(timeStr);

                boolean isLate = clockInTime[0].isAfter(STD_START);
                statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
                statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));

                // Late duration for the new column
                String lateStr = "--";
                if (isLate) {
                    Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                    lateStr = String.format("%02d:%02d:%02d",
                        lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
                }

                clockInBtn.setDisable(true);
                clockOutBtn.setDisable(false);
                lunchBtn.setDisable(false);

                d.attendanceDAO.saveAttendanceRecord(empId, today, clockInTime[0], null, null, null, null);

                // Update or insert the today row in the history table
                // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
                boolean updated = false;
                for (int i = 0; i < historyTable.getItems().size(); i++) {
                    String[] r = historyTable.getItems().get(i);
                    if (r.length >= 10 && today.toString().equals(r[9])) {
                        r[1] = timeStr;
                        r[6] = lateStr;
                        r[8] = isLate ? "Late (In Progress)" : "In Progress";
                        historyTable.getItems().set(i, r);
                        updated = true;
                        break;
                    }
                }
                if (!updated) {
                    historyTable.getItems().removeIf(r -> r.length >= 9 && "No entries yet".equals(r[8]));
                    String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                    historyTable.getItems().add(0, new String[]{
                        todayDisp, timeStr, "--", "--", "--", "--", lateStr, "--",
                        isLate ? "Late (In Progress)" : "In Progress", today.toString()
                    });
                }
                historyTable.refresh();
                d.addTransactionToHistory("Clocked In");
                d.showAlert("Clock In", "You have successfully clocked in at " + timeStr);
            });

            lunchBtn.setOnAction(e -> {
                if (!isOnLunch[0]) {
                    lunchStartTime[0] = LocalTime.now();
                    isOnLunch[0] = true;
                    String timeStr = lunchStartTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                    lunchStartRecord.setText(timeStr);

                    lunchBtn.setText("End Lunch Break");
                    lunchBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-background-radius: 8;");
                    statusLabel.setText("Status: On Lunch Break");
                    statusLabel.setTextFill(Color.web("#ffc107"));
                    clockOutBtn.setDisable(true);
                    lunchTimerLabel.setText("🍽 LUNCH STARTED — 60:00 remaining");
                    lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

                    d.attendanceDAO.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], null, null);
                    d.showAlert("Lunch Break", "Lunch break started at " + timeStr +
                        "\n\nNote: 1 hour limit. Excess will be tagged as overbreak.");
                } else {
                    lunchEndTime[0] = LocalTime.now();
                    isOnLunch[0] = false;
                    String timeStr = lunchEndTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                    lunchEndRecord.setText(timeStr);

                    long actualLunchMin = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                    Duration ob = Duration.ZERO;
                    if (actualLunchMin > STD_LUNCH_MIN) {
                        ob = Duration.ofMinutes(actualLunchMin - STD_LUNCH_MIN);
                        long overH = ob.toHours();
                        long overM = ob.toMinutesPart();
                        overbreakRecord.setText(String.format("%02d:%02d:00", overH, overM));
                        overbreakDuration[0] = ob;

                        Alert alert = new Alert(Alert.AlertType.WARNING);
                        alert.setTitle("Overbreak Warning");
                        alert.setHeaderText("Lunch Break Exceeded 1 Hour Limit");
                        alert.setContentText(String.format(
                            "Lunch Duration: %02d:%02d%nAllowed: 1:00%nOverbreak: %02d:%02d%n%n" +
                            "The overbreak time will be deducted from your working hours.",
                            actualLunchMin / 60, actualLunchMin % 60, overH, overM));
                        alert.showAndWait();
                    } else {
                        overbreakDuration[0] = Duration.ZERO;
                        overbreakRecord.setText("00:00:00");
                    }

                    lunchTimerLabel.setText("");
                    lunchBtn.setText("Start Lunch Break");
                    lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
                    statusLabel.setText("Status: Clocked In");
                    statusLabel.setTextFill(Color.web("#28a745"));
                    clockOutBtn.setDisable(false);

                    LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
                    d.attendanceDAO.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], lunchEndTime[0], obTime);

                    // Update lunch column in today's row: index [2], raw date now at [9]
                    String lunchStr = String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60);
                    for (int i = 0; i < historyTable.getItems().size(); i++) {
                        String[] r = historyTable.getItems().get(i);
                        if (r.length >= 10 && today.toString().equals(r[9])) {
                            r[2] = lunchStr;
                            historyTable.getItems().set(i, r);
                            break;
                        }
                    }
                    historyTable.refresh();
                }
            });

            clockOutBtn.setOnAction(e -> {
                clockOutTime[0] = LocalTime.now();
                final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
                String timeStr = clockOutTime[0].format(FMT12);
                clockOutRecord.setText(timeStr);

                // Net = gross − max(actual_lunch, 60 min mandatory)
                Duration gross = Duration.between(clockInTime[0], clockOutTime[0]);
                long actualLunchMin = (lunchStartTime[0] != null && lunchEndTime[0] != null)
                    ? Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes() : 0L;
                long effectiveLunchMin = Math.max(actualLunchMin, STD_LUNCH_MIN);
                Duration net = gross.minusMinutes(effectiveLunchMin);
                if (net.isNegative()) net = Duration.ZERO;

                long   netH     = net.toHours();
                long   netM     = net.toMinutesPart();
                double netHours = netH + netM / 60.0;
                double otHours  = Math.max(0.0, netHours - 8.0);

                // Late duration (how far past 08:00:00 the employee clocked in)
                boolean isLate = clockInTime[0].isAfter(STD_START);
                boolean isOT   = otHours > 0.001;
                String lateStr = "--";
                if (isLate) {
                    Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                    lateStr = String.format("%02d:%02d:%02d",
                        lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
                }

                // Status (no Undertime): employees working < 8 h are just "Complete"
                String status;
                if      (isLate && isOT) status = "Late + Overtime";
                else if (isLate)         status = "Late";
                else if (isOT)           status = "Overtime";
                else                     status = "Complete";

                statusLabel.setText("Status: " + status);
                statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : isOT ? "#0ea5e9" : "#16a34a"));

                clockOutBtn.setDisable(true);
                lunchBtn.setDisable(true);
                timeline.stop();

                Duration ob      = overbreakDuration[0];
                LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
                d.attendanceDAO.saveAttendanceRecord(empId, today,
                    clockInTime[0], clockOutTime[0], lunchStartTime[0], lunchEndTime[0], obTime);

                d.addTransactionToHistory("Clocked Out");

                // Update today's history row with final data
                // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
                for (int i = 0; i < historyTable.getItems().size(); i++) {
                    String[] r = historyTable.getItems().get(i);
                    if (r.length >= 10 && today.toString().equals(r[9])) {
                        String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                        String inTime    = clockInTime[0].format(FMT12);
                        String outTime   = clockOutTime[0].format(FMT12);
                        String lunchStr  = actualLunchMin > 0
                            ? String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60) : "--";
                        String netStr    = String.format("%02d:%02d", netH, netM);
                        String otStr     = otHours > 0.001 ? String.format("%.2f", otHours) : "--";
                        String obStr     = ob.toMinutes() > 0
                            ? String.format("%02d:%02d:%02d", ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()) : "--";
                        historyTable.getItems().set(i, new String[]{
                            todayDisp, inTime, lunchStr, outTime, netStr, otStr, lateStr, obStr, status, today.toString()
                        });
                        break;
                    }
                }
                historyTable.refresh();

                StringBuilder msg = new StringBuilder();
                msg.append("Clocked out at ").append(timeStr).append("\n\n");
                msg.append("Net Working Hours: ").append(String.format("%02d:%02d", netH, netM)).append("\n");
                msg.append("Status: ").append(status).append("\n");
                if (otHours > 0.001) msg.append(String.format("Overtime: %.2f hrs%n", otHours));
                if (ob.toMinutes() > 0)
                    msg.append(String.format("Overbreak Deducted: %02d:%02d:%02d",
                        ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
                d.showAlert("Clock Out", msg.toString());
            });

            // Double-click: note dialog for Late / Overtime / Overbreak rows
            historyTable.setOnMouseClicked(mouseEvent -> {
                if (mouseEvent.getClickCount() != 2) return;
                String[] sel = historyTable.getSelectionModel().getSelectedItem();
                if (sel == null || sel.length < 10) return;
                String rowStatus = sel[8]; // status is now at index 8
                boolean needsNote = rowStatus.contains("Late")
                    || rowStatus.contains("Overtime") || rowStatus.contains("OT")
                    || rowStatus.contains("Overbreak");
                if (!needsNote) return;
                try {
                    LocalDate noteDate = LocalDate.parse(sel[9]); // raw ISO date now at index 9
                    showAttendanceNoteDialog(empId, noteDate, rowStatus, sel[0]);
                } catch (Exception ex) { log.error("[BaseDashboard] " + ex.getMessage()); }
            });

            Button closeBtn = new Button("Close");
            closeBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 8 25; -fx-background-radius: 5;");
            closeBtn.setOnAction(e -> attendanceStage.close());

            layout.getChildren().addAll(
                titleLabel, dateTimeLabel, separator,
                statusLabel, durationLabel, lunchTimerLabel, overbreakLabel,
                buttonContainer, recordBox,
                historyTitle, historyTable,
                closeBtn);

            Scene scene = new Scene(layout);
            attendanceStage.setScene(scene);
            attendanceStage.show();

        } catch (Exception e) {
            d.showAlert("Error", "Could not open Attendance: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    String[] attendanceDbRowToDisplay(Map<String, Object> row) {
        final long      STD_LUNCH_MIN = 60L;
        final LocalTime STD_START     = LocalTime.of(8, 0, 0);
        final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm:ss a");

        LocalDate sqlDate       = (LocalDate) row.get("date");
        LocalTime sqlIn         = (LocalTime) row.get("time_in");
        LocalTime sqlOut        = (LocalTime) row.get("time_out");
        LocalTime sqlLunchStart = (LocalTime) row.get("break_out");
        LocalTime sqlLunchEnd   = (LocalTime) row.get("break_in");
        LocalTime sqlOb         = (LocalTime) row.get("over_break");

        String rawDate  = sqlDate != null ? sqlDate.toString() : "";
        String dispDate = sqlDate != null
            ? sqlDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")) : "--";

        // Clock-in / clock-out displayed in 12-hour format with seconds
        String inStr  = sqlIn  != null ? sqlIn.format(TIME_12H)  : "--";
        String outStr = sqlOut != null ? sqlOut.format(TIME_12H) : "--";

        // Actual lunch duration (guard against legacy rows where break times are reversed)
        long   actualLunchMin = 0L;
        String lunchStr       = "--";
        if (sqlLunchStart != null && sqlLunchEnd != null) {
            long raw = Duration.between(sqlLunchStart, sqlLunchEnd).toMinutes();
            actualLunchMin = Math.max(0L, raw); // clamp: reversed legacy data must not produce negative display
            if (actualLunchMin > 0) {
                lunchStr = String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60);
            }
        }

        // Overbreak duration: HH:MM:SS
        String obStr = "--";
        if (sqlOb != null) {
            LocalTime obTime = sqlOb;
            if (!obTime.equals(LocalTime.MIDNIGHT)) {
                Duration ob = Duration.between(LocalTime.MIDNIGHT, obTime);
                obStr = String.format("%02d:%02d:%02d", ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart());
            }
        }

        // Late duration: HH:MM:SS (how far past 08:00:00 the employee clocked in)
        String lateStr = "--";
        if (sqlIn != null) {
            LocalTime inTime = sqlIn;
            if (inTime.isAfter(STD_START)) {
                Duration lateDur = Duration.between(STD_START, inTime);
                lateStr = String.format("%02d:%02d:%02d",
                    lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
            }
        }

        // Net hours and status (no Undertime: employees working < 8 h are "Complete")
        String netStr = "--";
        String otStr  = "--";
        String status = "--";

        if (sqlIn != null && sqlOut != null) {
            Duration gross          = Duration.between(sqlIn, sqlOut);
            long     effectiveLunch = Math.max(actualLunchMin, STD_LUNCH_MIN);
            Duration net            = gross.minusMinutes(effectiveLunch);
            if (net.isNegative()) net = Duration.ZERO;

            long   netH     = net.toHours();
            long   netM     = net.toMinutesPart();
            double netHours = netH + netM / 60.0;
            double otHours  = Math.max(0.0, netHours - 8.0);

            netStr = String.format("%02d:%02d", netH, netM);
            otStr  = otHours > 0.001 ? String.format("%.2f", otHours) : "--";

            boolean isLate = sqlIn.isAfter(STD_START);
            boolean isOT   = otHours > 0.001;

            if      (isLate && isOT) status = "Late + Overtime";
            else if (isLate)         status = "Late";
            else if (isOT)           status = "Overtime";
            else                     status = "Complete";

        } else if (sqlIn != null) {
            boolean isLate = sqlIn.isAfter(STD_START);
            status = isLate ? "Late (In Progress)" : "In Progress";
        }

        // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
        return new String[]{dispDate, inStr, lunchStr, outStr, netStr, otStr, lateStr, obStr, status, rawDate};
    }

    void showAttendanceNoteDialog(String empId, LocalDate date, String status, String displayDate) {
        Stage noteStage = new Stage();
        noteStage.initModality(Modality.APPLICATION_MODAL);
        noteStage.setTitle("Attendance Note — " + displayDate);
        noteStage.setWidth(480);
        noteStage.setHeight(340);
        noteStage.setResizable(false);

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f8f9fa;");

        Label heading = new Label("Attendance Note Required");
        heading.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        heading.setTextFill(Color.web("#2c3e50"));

        Label subheading = new Label(displayDate + "  —  " + status);
        subheading.setFont(Font.font("Segoe UI", 13));
        subheading.setTextFill(Color.web("#6c757d"));

        Label instruction = new Label("Please provide a brief explanation for this attendance record:");
        instruction.setFont(Font.font("Segoe UI", 12));
        instruction.setTextFill(Color.web("#495057"));
        instruction.setWrapText(true);

        TextArea noteArea = new TextArea();
        noteArea.setPromptText("Enter your explanation here...");
        noteArea.setWrapText(true);
        noteArea.setPrefHeight(110);
        noteArea.setFont(Font.font("Segoe UI", 13));
        noteArea.setStyle(
            "-fx-border-color: #ced4da; -fx-border-radius: 5; -fx-background-radius: 5; " +
            "-fx-focus-color: #008080; -fx-faint-focus-color: rgba(0,128,128,0.1);");

        // Pre-load any existing note from DB
        try {
            List<Map<String, Object>> rows = d.attendanceDAO.getAttendanceHistory(empId, 60);
            for (Map<String, Object> r : rows) {
                LocalDate d = (LocalDate) r.get("date");
                if (d != null && d.equals(date)) {
                    String existing = (String) r.get("notes");
                    if (existing != null && !existing.isBlank()) {
                        noteArea.setText(existing);
                    }
                    break;
                }
            }
        } catch (Exception ignored) { log.error("Ignored exception: " + ignored.getMessage()); }

        HBox btnRow = new HBox(10);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 8 20; -fx-background-radius: 5;");
        cancelBtn.setOnAction(ev -> noteStage.close());

        Button saveBtn = new Button("Save Note");
        saveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 8 20; -fx-background-radius: 5;");
        saveBtn.setOnAction(ev -> {
            String text = noteArea.getText().trim();
            if (text.isEmpty()) {
                d.showAlert("Validation", "Please enter a note before saving.");
                return;
            }
            boolean ok = d.attendanceDAO.saveAttendanceNote(empId, date, text);
            if (ok) {
                d.showAlert("Saved", "Note saved successfully.");
                noteStage.close();
            } else {
                d.showAlert("Error", "Could not save note. Please try again.");
            }
        });

        btnRow.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(heading, subheading, instruction, noteArea, btnRow);

        Scene scene = new Scene(root);
        noteStage.setScene(scene);
        noteStage.show();
    }

    void openBenefitsView() {
        d.showAlert("Benefits", "Your Benefits:\n\n• Rice Subsidy: ₱1,500/month\n• Clothing Allowance: ₱1,000/month\n• Phone Allowance: ₱1,000/month\n• Health Insurance: Active\n• Pag-IBIG: Active\n• PhilHealth: Active\n• SSS: Active");
    }

    void openHelpView() {
        d.showAlert("Help & Support", "MotorPH Payroll System Help\n\nFor assistance, please contact:\n\nHR Department: hr@motorph.com\nIT Support: support@motorph.com\n\nPhone: (02) 8123-4567");
    }

    String[] getCurrentUserLeaveStatus() {
        return com.motorph.payroll.service.DashboardDataService.getLatestLeaveStatus(d.currentUser.getUsername());
    }

    List<ModuleCard> getEmployeeModules() {
        List<ModuleCard> modules = new ArrayList<>();
        modules.add(new ModuleCard(AppIcons.PROFILE,    "My Profile",  "View personal info", "View and manage your personal information and contact details", Color.rgb(52, 152, 219)));
        modules.add(new ModuleCard(AppIcons.DOCUMENT,   "My Payslips", "View payslips",      "Access your salary payslips and payment history",             Color.rgb(46, 204, 113)));
        modules.add(new ModuleCard(AppIcons.LEAVE,      "Leave",       "Request leave",      "Submit leave requests and view leave balance",                 Color.rgb(241, 196, 15)));
        modules.add(new ModuleCard(AppIcons.ATTENDANCE, "Attendance",  "Clock In/Out & Timecard", "Clock in/out and view attendance history with export", Color.rgb(155, 89, 182)));
        modules.add(new ModuleCard(AppIcons.SECURITY,   "Password Management", "Change password",  "Manage your account password and security settings",              Color.rgb(231, 76, 60)));
        modules.add(new ModuleCard(AppIcons.HELP,       "Help & Support", "IT tickets & HR concerns", "Submit IT support tickets or report a grievance, concern, or recognition", Color.rgb(149, 165, 166)));
        return modules;
    }

    VBox createModernModuleCard(ModuleCard module) {
        // Larger card size proportional to frame
        VBox card = new VBox(10);
        card.setPadding(new Insets(22));
        card.setSpacing(10);
        card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10;");
        card.setPrefSize(240, 155);
        card.setMaxSize(240, 155);
        card.setAlignment(Pos.CENTER);
        
        // Icon loaded from resource file
        ImageView iconView = module.getIcon().toImageView(32);

        // Title - larger font
        Label titleLabel = new Label(module.getTitle());
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLabel.setTextFill(Color.rgb(30, 41, 59));
        titleLabel.setAlignment(Pos.CENTER);

        // Description - larger font
        Label descLabel = new Label(module.getDescription());
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.rgb(100, 116, 139));
        descLabel.setWrapText(false);
        descLabel.setMaxWidth(180);
        descLabel.setAlignment(Pos.CENTER);

        card.getChildren().addAll(iconView, titleLabel, descLabel);
        
        // Hover effect - teal theme
        card.setOnMouseEntered(e -> {
            card.setStyle("-fx-background-color: #e0f2f1; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-color: #008080; -fx-border-width: 1; -fx-border-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,128,128,0.25), 12, 0, 0, 4);");
        });
        
        card.setOnMouseExited(e -> {
            card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10;");
        });
        
        // Click handler - implement business logic
        card.setOnMouseClicked(e -> {
            d.handleModuleClick(module.getTitle());
        });
        
        return card;
    }

    void openAddEmployeeDialog_unused() { }
}
