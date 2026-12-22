package com.motorph.payroll.javafx;

import com.motorph.payroll.model.auth.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.Duration;
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;

/**
 * Role/feature views extracted from {@link BaseDashboard}.
 Same package gives access to the host's protected shell helpers via {@link #d}.
 */
import com.motorph.payroll.javafx.BaseDashboard.ModuleCfg;

class AdminViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AdminViews.class);

    private final BaseDashboard d;

    AdminViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createAdminDashboard() {
        int[] _bs0 = com.motorph.payroll.service.DashboardDataService.getBatchedAdminStats();
        int totalEmp = _bs0[0], onLeaveToday = _bs0[1], openTickets = _bs0[2], deptCount = _bs0[3];

        VBox layout = new VBox(24);
        layout.setPadding(new Insets(30, 40, 30, 40));
        layout.setStyle("-fx-background-color:#f8fafc;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        layout.setFillWidth(true);

        HBox headerRow = new HBox(20);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        VBox greetBox = new VBox(7);
        int hr = LocalDateTime.now().getHour();
        String tod = hr < 12 ? "Good Morning" : hr < 17 ? "Good Afternoon" : "Good Evening";
        Label greetLbl = new Label(tod + ", " + d.currentUser.getFullName().split(" ")[0] + "!");
        greetLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        greetLbl.setTextFill(Color.web("#0f172a"));
        Label adminBadgeLbl = new Label("⚡  System Administrator  •  Full Access");
        adminBadgeLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        adminBadgeLbl.setTextFill(Color.web("#b91c1c"));
        adminBadgeLbl.setStyle("-fx-background-color:#fef2f2; -fx-padding:5 14; -fx-background-radius:20;" +
            "-fx-border-color:#fca5a5; -fx-border-width:1; -fx-border-radius:20;");
        greetBox.getChildren().addAll(greetLbl, adminBadgeLbl);

        Region hSpacer = new Region(); HBox.setHgrow(hSpacer, Priority.ALWAYS);

        HBox statsRow = new HBox(14);
        statsRow.setAlignment(Pos.CENTER_RIGHT);
        VBox sc1 = d.createMiniStatCard("Employees",     String.valueOf(totalEmp),    AppIcons.TEAM,       "#008080");
        VBox sc2 = d.createMiniStatCard("On Leave Today", String.valueOf(onLeaveToday), AppIcons.LEAVE,    "#f59e0b");
        VBox sc3 = d.createMiniStatCard("Open Tickets",  String.valueOf(openTickets), AppIcons.TARGET,     "#ef4444");
        VBox sc4 = d.createMiniStatCard("Departments",   String.valueOf(deptCount),   AppIcons.ANALYTICS,  "#8b5cf6");
        sc1.setCursor(javafx.scene.Cursor.HAND);
        sc1.setOnMouseClicked(e -> d.navigateAdminTo(d.createEmployeeManagementCardWithBack()));
        sc2.setCursor(javafx.scene.Cursor.HAND);
        sc2.setOnMouseClicked(e -> d.navigateAdminTo(d.createHRLeaveManagementView()));
        sc3.setCursor(javafx.scene.Cursor.HAND);
        sc3.setOnMouseClicked(e -> d.navigateAdminTo(d.createITHelpDeskView("Open")));
        sc4.setCursor(javafx.scene.Cursor.HAND);
        sc4.setOnMouseClicked(e -> d.navigateAdminTo(d.createManagementDepartmentReportsView()));
        statsRow.getChildren().addAll(sc1, sc2, sc3, sc4);
        try {
            javafx.scene.control.Label _eL = (javafx.scene.control.Label)((HBox)sc1.getChildren().get(0)).getChildren().get(1);
            javafx.scene.control.Label _lL = (javafx.scene.control.Label)((HBox)sc2.getChildren().get(0)).getChildren().get(1);
            javafx.scene.control.Label _tL = (javafx.scene.control.Label)((HBox)sc3.getChildren().get(0)).getChildren().get(1);
            javafx.scene.control.Label _dL = (javafx.scene.control.Label)((HBox)sc4.getChildren().get(0)).getChildren().get(1);
            javafx.animation.Timeline _at = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(30), _ev ->
                    new Thread(() -> {
                        int[] _bs=com.motorph.payroll.service.DashboardDataService.getBatchedAdminStats();
                        int _e=_bs[0], _l=_bs[1], _t=_bs[2], _d=_bs[3];
                        Platform.runLater(() -> {
                            _eL.setText(String.valueOf(_e)); _lL.setText(String.valueOf(_l));
                            _tL.setText(String.valueOf(_t)); _dL.setText(String.valueOf(_d));
                        });
                    }, "admin-stat-refresh").start()
                ));
            _at.setCycleCount(javafx.animation.Animation.INDEFINITE);
            _at.play();
            layout.sceneProperty().addListener((_ob,_ov,_nv) -> { if (_nv==null) _at.stop(); });
        } catch (Exception _ignored) { log.error("Ignored exception: " + _ignored.getMessage()); }

        headerRow.getChildren().addAll(greetBox, hSpacer, statsRow);

        HBox mainRow = new HBox(30);
        mainRow.setAlignment(Pos.TOP_LEFT);

        VBox sectionsCol = new VBox(20);
        HBox.setHgrow(sectionsCol, Priority.ALWAYS);

        sectionsCol.getChildren().addAll(
            createAdminSection("HR & People", "#008080", java.util.List.of(
                new ModuleCfg(AppIcons.TEAM,       "Employee Management",
                    "Add, edit, delete, and view employees",        "#008080",
                    () -> { d.addTransactionToHistory("Employee Management Accessed");
                            d.navigateAdminTo(d.createEmployeeManagementCardWithBack()); }),
                new ModuleCfg(AppIcons.ATTENDANCE, "Attendance Tracking",
                    "View and manage all employee attendance",        "#22c55e",
                    () -> { d.addTransactionToHistory("Attendance Tracking Accessed");
                            d.navigateAdminTo(d.createHRAttendanceTrackingView()); }),
                new ModuleCfg(AppIcons.LEAVE,      "Leave Management",
                    "Approve and manage all leave requests",          "#d97706",
                    () -> { d.addTransactionToHistory("Leave Management Accessed");
                            d.navigateAdminTo(d.createHRLeaveManagementView()); })
            )),
            createAdminSection("Finance & Payroll", "#3b82f6", java.util.List.of(
                new ModuleCfg(AppIcons.MONEY,     "Payroll Processing",
                    "Calculate and disburse employee salaries",       "#3b82f6",
                    () -> { d.addTransactionToHistory("Payroll Processing Accessed");
                            d.navigateAdminTo(d.createPayrollProcessingView()); }),
                new ModuleCfg(AppIcons.SETTINGS,  "Payroll Adjustments",
                    "Correct and adjust payroll records",             "#22c55e",
                    () -> { d.addTransactionToHistory("Payroll Adjustments Accessed");
                            d.navigateTo(d.createPayrollAdjustmentsView()); }),
                new ModuleCfg(AppIcons.DOCUMENT,  "Financial Reports",
                    "P&L, balance sheets, financial summaries",       "#8b5cf6",
                    () -> { d.addTransactionToHistory("Financial Reports Accessed");
                            d.navigateAdminTo(d.createFinancialReportsView()); })
            )),
            createAdminSection("IT & System", "#dc2626", java.util.List.of(
                new ModuleCfg(AppIcons.TARGET,    "IT Help Desk",
                    "Manage and resolve all support tickets",         "#3b82f6",
                    () -> { d.addTransactionToHistory("Help Desk Accessed");
                            d.navigateAdminTo(d.createITHelpDeskView(null)); }),
                new ModuleCfg(AppIcons.SECURITY,  "Security & Accounts",
                    "User accounts, credentials, and access control", "#dc2626",
                    () -> { d.addTransactionToHistory("Security Accessed");
                            d.navigateAdminTo(d.createITSecurityView()); }),
                new ModuleCfg(AppIcons.SETTINGS,  "System Maintenance",
                    "System updates, patches, and health checks",     "#d97706",
                    () -> { d.addTransactionToHistory("System Maintenance Accessed");
                            d.navigateAdminTo(createSystemMaintenanceView()); })
            )),
            createAdminSection("Reports & Analytics", "#8b5cf6", java.util.List.of(
                new ModuleCfg(AppIcons.ANALYTICS, "Department Reports",
                    "Headcount, attendance, leave & productivity",    "#8b5cf6",
                    () -> { d.addTransactionToHistory("Department Reports Accessed");
                            d.navigateAdminTo(d.createManagementDepartmentReportsView()); }),
                new ModuleCfg(AppIcons.TEAM,      "Employee Directory",
                    "Full directory — name, role, dept, salary",      "#008080",
                    () -> { d.addTransactionToHistory("Employee Directory Accessed");
                            d.navigateAdminTo(d.createUnifiedEmployeeDirectoryView("admin")); }),
                new ModuleCfg(AppIcons.DOCUMENT,  "Audit Trail",
                    "System-wide activity and change logs",           "#64748b",
                    () -> { d.addTransactionToHistory("Audit Trail Accessed");
                            d.navigateAdminTo(createAuditTrailView()); })
            ))
        );

        VBox activityPanel = createAdminActivityPanel();
        mainRow.getChildren().addAll(sectionsCol, activityPanel);
        HBox.setHgrow(activityPanel, Priority.NEVER);
        VBox.setVgrow(activityPanel, Priority.NEVER); // Constrain height to match content

        layout.getChildren().addAll(headerRow, mainRow);

        ScrollPane outerScroll = new ScrollPane(layout);
        outerScroll.setFitToWidth(true);
        outerScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        outerScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        outerScroll.setStyle("-fx-background-color:#f8fafc; -fx-background:#f8fafc;");
        outerScroll.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        VBox wrapper = new VBox(outerScroll);
        VBox.setVgrow(outerScroll, Priority.ALWAYS);
        wrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return wrapper;
    }

    VBox createAdminActivityPanel() {
        VBox panel = new VBox(0);
        panel.setPrefWidth(300);
        panel.setMaxWidth(300);
        panel.setMinWidth(300);
        panel.setMaxHeight(400); // Constrain height to align with stat cards area
        panel.setStyle(
            "-fx-background-color:white; -fx-background-radius:12;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:12;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.07),8,0,0,3);");

        HBox headerBar = new HBox(10);
        headerBar.setAlignment(Pos.CENTER_LEFT);
        headerBar.setPadding(new Insets(16, 18, 14, 18));
        headerBar.setStyle("-fx-background-color:#0f172a; -fx-background-radius:12 12 0 0;");
        Label titleLbl = new Label("Employee Activity Log");
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        titleLbl.setTextFill(Color.WHITE);
        Region hSp = new Region(); HBox.setHgrow(hSp, Priority.ALWAYS);
        Label countBadge = new Label("loading…");
        countBadge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        countBadge.setTextFill(Color.web("#0f172a"));
        countBadge.setStyle("-fx-background-color:#94a3b8; -fx-padding:2 8; -fx-background-radius:10;");
        headerBar.getChildren().addAll(titleLbl, hSp, countBadge);

        VBox itemsBox = new VBox(0);
        itemsBox.setFillWidth(true);

        DateTimeFormatter dbFmt   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter dispFmt = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm:ss a");

        // Background loader: queries DB, rebuilds itemsBox on FX thread
        Runnable loadRows = () -> new Thread(() -> {
            java.util.List<String[]> rows =
                com.motorph.payroll.service.DashboardDataService.getAuditLog(50);

            final java.util.List<String[]> finalRows = rows;
            Platform.runLater(() -> {
                itemsBox.getChildren().clear();
                if (finalRows.isEmpty()) {
                    Label empty = new Label("No activity recorded yet.");
                    empty.setFont(Font.font("Segoe UI", 12));
                    empty.setTextFill(Color.web("#94a3b8"));
                    empty.setPadding(new Insets(24, 16, 24, 16));
                    itemsBox.getChildren().add(empty);
                    countBadge.setText("0 entries");
                    return;
                }
                countBadge.setText(finalRows.size() + " entries");
                for (int i = 0; i < finalRows.size(); i++) {
                    String[] r = finalRows.get(i);
                    String empId   = r[0];
                    String empName = r[1];
                    String action  = r[2];
                    String tsDisplay;
                    try {
                        tsDisplay = LocalDateTime.parse(r[3], dbFmt).format(dispFmt);
                    } catch (Exception ex) { tsDisplay = r[3]; }

                    boolean even = (i % 2 == 0);
                    HBox row = new HBox(12);
                    row.setAlignment(Pos.TOP_LEFT);
                    row.setPadding(new Insets(10, 14, 10, 14));
                    row.setStyle("-fx-background-color:" + (even ? "#f8fafc" : "white") + ";");

                    StackPane dot = new StackPane();
                    dot.setMinSize(9, 9); dot.setMaxSize(9, 9);
                    dot.setStyle("-fx-background-color:" + d.getTransactionColor(action) + "; -fx-background-radius:5;");
                    VBox.setMargin(dot, new Insets(4, 0, 0, 0));

                    VBox txt = new VBox(3);
                    HBox.setHgrow(txt, Priority.ALWAYS);

                    Label whoLbl = new Label(empId + "  ·  " + empName);
                    whoLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
                    whoLbl.setTextFill(Color.web("#334155"));
                    whoLbl.setWrapText(true);
                    whoLbl.setMaxWidth(220);

                    Label actLbl = new Label(action);
                    actLbl.setFont(Font.font("Segoe UI", 12));
                    actLbl.setTextFill(Color.web("#1e293b"));
                    actLbl.setWrapText(true);
                    actLbl.setMaxWidth(220);

                    Label tsLbl = new Label(tsDisplay);
                    tsLbl.setFont(Font.font("Segoe UI", 10));
                    tsLbl.setTextFill(Color.web("#94a3b8"));

                    txt.getChildren().addAll(whoLbl, actLbl, tsLbl);
                    row.getChildren().addAll(dot, txt);
                    itemsBox.getChildren().add(row);

                    if (i < finalRows.size() - 1) {
                        Region div = new Region();
                        div.setPrefHeight(1);
                        div.setMaxWidth(Double.MAX_VALUE);
                        div.setStyle("-fx-background-color:#f1f5f9;");
                        itemsBox.getChildren().add(div);
                    }
                }
            });
        }, "audit-log-loader").start();

        loadRows.run();

        // Auto-refresh every 20 seconds
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(20),
                ev -> loadRows.run()));
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();

        // Stop timeline when panel leaves the scene (user navigated away)
        panel.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) timeline.stop();
            else timeline.play();
        });

        ScrollPane scroll = new ScrollPane(itemsBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background:transparent; -fx-background-color:transparent;");
        scroll.setMinHeight(200);
        scroll.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button refreshBtn = new Button("View All Logs");
        refreshBtn.setMaxWidth(Double.MAX_VALUE);
        refreshBtn.setStyle(
            "-fx-background-color:#f1f5f9; -fx-text-fill:#3b82f6; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;");
        refreshBtn.setOnMouseEntered(ev -> refreshBtn.setStyle(
            "-fx-background-color:#dbeafe; -fx-text-fill:#1d4ed8; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;"));
        refreshBtn.setOnMouseExited(ev -> refreshBtn.setStyle(
            "-fx-background-color:#f1f5f9; -fx-text-fill:#3b82f6; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;"));
        refreshBtn.setOnAction(ev -> d.navigateTo(createAuditTrailView()));

        panel.getChildren().addAll(headerBar, scroll, refreshBtn);
        return panel;
    }

    VBox createAuditTrailView() {
        VBox layout = new VBox(16);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");
        layout.setFillWidth(true);
        VBox.setVgrow(layout, Priority.ALWAYS);

        HBox header = d.createStandardHeader("Back to Dashboard", "Audit Trail — System Activity Log", "#64748b");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        java.util.List<String[]> allRows =
            com.motorph.payroll.service.DashboardDataService.getAuditLog(500);

        long todayCount = allRows.stream()
            .filter(r -> r[3] != null && r[3].startsWith(LocalDate.now().toString()))
            .count();
        long uniqueUsers = allRows.stream().map(r -> r[0]).distinct().count();

        VBox c1 = d.createSysMetricCard("Total Entries",    String.valueOf(allRows.size()), "#64748b");
        VBox c2 = d.createSysMetricCard("Unique Users",     String.valueOf(uniqueUsers),   "#3b82f6");
        VBox c3 = d.createSysMetricCard("Today's Activity", String.valueOf(todayCount),    "#22c55e");
        HBox.setHgrow(c1, Priority.ALWAYS);
        HBox.setHgrow(c2, Priority.ALWAYS);
        HBox.setHgrow(c3, Priority.ALWAYS);
        HBox statsRow = new HBox(16, c1, c2, c3);
        statsRow.setFillHeight(true);

        TextField searchField = new TextField();
        searchField.setPromptText("Search by employee ID, name, or action\u2026");
        searchField.setStyle("-fx-background-radius:6; -fx-border-color:#e2e8f0; -fx-border-radius:6; -fx-padding:8 12; -fx-font-size:13;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        DatePicker fromPicker = new DatePicker();
        fromPicker.setPromptText("From date");
        fromPicker.setPrefWidth(145);

        DatePicker toPicker = new DatePicker();
        toPicker.setPromptText("To date");
        toPicker.setPrefWidth(145);

        Button clearBtn = new Button("\u2715 Clear Filters");
        clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b; -fx-font-weight:bold;" +
            "-fx-padding:8 14; -fx-background-radius:6; -fx-cursor:hand;");
        clearBtn.setOnMouseEntered(ev -> clearBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:8 14; -fx-background-radius:6; -fx-cursor:hand;"));
        clearBtn.setOnMouseExited(ev -> clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b;" +
            "-fx-font-weight:bold; -fx-padding:8 14; -fx-background-radius:6; -fx-cursor:hand;"));

        HBox filterBar = new HBox(12, searchField, fromPicker, toPicker, clearBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(14, 18, 14, 18));
        filterBar.setStyle(
            "-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle(
            "-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-focus-color:transparent; -fx-faint-focus-color:transparent;");
        table.setPlaceholder(new Label("No audit log entries match the current filters."));
        VBox.setVgrow(table, Priority.ALWAYS);

        DateTimeFormatter dbFmt   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter dispFmt = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm:ss a");

        TableColumn<String[], String> tsCol = new TableColumn<>("Timestamp");
        tsCol.setMinWidth(200);
        tsCol.setCellValueFactory(d -> {
            try {
                return new javafx.beans.property.SimpleStringProperty(
                    LocalDateTime.parse(d.getValue()[3], dbFmt).format(dispFmt));
            } catch (Exception ex) {
                return new javafx.beans.property.SimpleStringProperty(
                    d.getValue().length > 3 ? d.getValue()[3] : "");
            }
        });

        TableColumn<String[], String> idCol = new TableColumn<>("Emp ID");
        idCol.setMinWidth(70); idCol.setMaxWidth(100);
        idCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 ? d.getValue()[0] : ""));

        TableColumn<String[], String> nameCol = new TableColumn<>("Employee Name");
        nameCol.setMinWidth(160);
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 ? d.getValue()[1] : ""));

        TableColumn<String[], String> actionCol = new TableColumn<>("Action / Event");
        actionCol.setMinWidth(250);
        actionCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 ? d.getValue()[2] : ""));
        actionCol.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle("-fx-text-fill:" + d.getTransactionColor(item) + "; -fx-font-weight:bold;");
            }
        });

        table.getColumns().add(tsCol);
        table.getColumns().add(idCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(actionCol);

        // Industry-standard JavaFX filter pattern: FilteredList + SortedList
        // FilteredList holds a predicate that gates which rows the table sees.
        // SortedList wraps it so column-header sorting also works.
        javafx.collections.ObservableList<String[]> masterData =
            javafx.collections.FXCollections.observableArrayList(allRows);
        javafx.collections.transformation.FilteredList<String[]> filteredData =
            new javafx.collections.transformation.FilteredList<>(masterData, p -> true);
        javafx.collections.transformation.SortedList<String[]> sortedData =
            new javafx.collections.transformation.SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedData);

        Label countLbl = new Label("Showing " + allRows.size() + " of " + allRows.size() + " entries");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        // Single predicate-update method — the only place filtering logic lives.
        Runnable applyFilter = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
            LocalDate from = fromPicker.getValue();
            LocalDate to   = toPicker.getValue();
            if (q.isEmpty() && from == null && to == null) {
                filteredData.setPredicate(p -> true);
            } else {
                filteredData.setPredicate(r -> {
                    boolean matchText = q.isEmpty()
                        || (r.length > 0 && r[0] != null && r[0].toLowerCase().contains(q))
                        || (r.length > 1 && r[1] != null && r[1].toLowerCase().contains(q))
                        || (r.length > 2 && r[2] != null && r[2].toLowerCase().contains(q));
                    String dateStr = (r.length > 3 && r[3] != null && r[3].length() >= 10)
                        ? r[3].substring(0, 10) : "";
                    boolean matchFrom = from == null || (!dateStr.isEmpty() && dateStr.compareTo(from.toString()) >= 0);
                    boolean matchTo   = to   == null || (!dateStr.isEmpty() && dateStr.compareTo(to.toString())   <= 0);
                    return matchText && matchFrom && matchTo;
                });
            }
            countLbl.setText("Showing " + filteredData.size() + " of " + masterData.size() + " entries");
        };

        searchField.textProperty().addListener((obs, ov, nv) -> applyFilter.run());
        fromPicker.valueProperty().addListener((obs, ov, nv) -> applyFilter.run());
        toPicker.valueProperty().addListener((obs, ov, nv) -> applyFilter.run());

        // Clear: reset controls, then force predicate back to "show all".
        // The explicit setPredicate call is the key — it guarantees a clean state
        // regardless of what the individual property listeners did while we were
        // clearing the controls one by one.
        clearBtn.setOnAction(e -> {
            searchField.clear();
            fromPicker.setValue(null);
            toPicker.setValue(null);
            filteredData.setPredicate(p -> true);
            countLbl.setText("Showing " + masterData.size() + " of " + masterData.size() + " entries");
        });

        // Refresh: reload data from DB on a background thread, then update the
        // master list in place so the current filter/sort state is preserved.
        Button refreshBtn = new Button("\u27f3  Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6; -fx-cursor:hand;");
        refreshBtn.setOnMouseEntered(ev -> refreshBtn.setStyle("-fx-background-color:#475569; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 20; -fx-background-radius:6; -fx-cursor:hand;"));
        refreshBtn.setOnMouseExited(ev -> refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 20; -fx-background-radius:6; -fx-cursor:hand;"));
        refreshBtn.setOnAction(e -> {
            refreshBtn.setDisable(true);
            refreshBtn.setText("Loading\u2026");
            new Thread(() -> {
                java.util.List<String[]> fresh =
                    com.motorph.payroll.service.DashboardDataService.getAuditLog(500);
                Platform.runLater(() -> {
                    masterData.setAll(fresh);
                    applyFilter.run();
                    refreshBtn.setDisable(false);
                    refreshBtn.setText("\u27f3  Refresh");
                });
            }, "audit-log-refresh").start();
        });

        Region bSpacer = new Region();
        HBox.setHgrow(bSpacer, Priority.ALWAYS);
        HBox bottomBar = new HBox(12, countLbl, bSpacer, refreshBtn);
        bottomBar.setAlignment(Pos.CENTER_LEFT);

        layout.getChildren().addAll(header, statsRow, filterBar, table, bottomBar);
        return layout;
    }

    VBox createSystemMaintenanceView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "System Maintenance", "#d97706");
        Button smBackBtn = (Button) header.getChildren().get(0);
        smBackBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        // ── Async-loaded stat cards ──────────────────────────────────────────
        Label dbValLbl   = new Label("—");
        Label empValLbl  = new Label("—");
        Label logValLbl  = new Label("—");
        Label tickValLbl = new Label("—");
        for (Label l : new Label[]{dbValLbl, empValLbl, logValLbl, tickValLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));

        HBox statsRow = new HBox(20,
            d.buildMaintStatCard("Database Status",    dbValLbl,   "#22c55e"),
            d.buildMaintStatCard("Total Employees",    empValLbl,  "#3b82f6"),
            d.buildMaintStatCard("Audit Log Entries",  logValLbl,  "#d97706"),
            d.buildMaintStatCard("Open IT Tickets",    tickValLbl, "#ef4444"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── System info + DB info (side-by-side) ─────────────────────────────
        long[] heapMb = com.motorph.payroll.service.SystemMonitorService.getHeapUsageMb();
        long usedMB = heapMb[0];
        long maxMB  = heapMb[1];
        VBox sysCard = d.buildMaintInfoCard("System Information", "#d97706", new String[][]{
            {"Application",      "MotorPH Payroll System v1.0.0"},
            {"Java Version",     System.getProperty("java.version")},
            {"Operating System", System.getProperty("os.name") + " " + System.getProperty("os.version")},
            {"Heap Memory",      usedMB + " MB used / " + maxMB + " MB max"},
            {"CPU Cores",        String.valueOf(
                com.motorph.payroll.service.SystemMonitorService.getAvailableProcessors())}
        });
        VBox dbCard = d.buildMaintInfoCard("Database Information", "#3b82f6", new String[][]{
            {"Database Engine",  "MySQL"},
            {"Schema",           "payrollsystemdatabase_test"},
            {"Connection Mode",  "Per-operation (isolated connections)"},
            {"Schema Auto-init", "Enabled"},
            {"Snapshot Time",    LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm"))}
        });
        HBox infoRow = new HBox(20, sysCard, dbCard);
        infoRow.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(sysCard, Priority.ALWAYS);
        HBox.setHgrow(dbCard,  Priority.ALWAYS);

        // ── Maintenance actions ───────────────────────────────────────────────
        Label actTitle = new Label("Maintenance Actions");
        actTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        actTitle.setTextFill(Color.web("#0f172a"));

        // Action 1 — Test DB connection
        HBox testRow = d.buildMaintActionRow(
            "Test Database Connection",
            "Verify the application can reach the database server",
            "#3b82f6",
            ev -> {
                boolean ok = DashboardDataService.testDbConnection();
                Alert a = new Alert(ok ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR);
                a.setTitle("Database Connection Test");
                a.setHeaderText(ok ? "Connection Successful" : "Connection Failed");
                a.setContentText(ok
                    ? "The database is reachable and responding normally."
                    : "Could not connect to the database. Verify d.db.properties and ensure MySQL is running.");
                a.showAndWait();
            });

        // Action 2 — Purge old audit logs
        HBox purgeRow = d.buildMaintActionRow(
            "Purge Audit Logs Older Than 90 Days",
            "Permanently removes stale system audit entries to reclaim space",
            "#ef4444",
            ev -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirm Purge");
                confirm.setHeaderText("Purge Old Audit Logs?");
                confirm.setContentText(
                    "All audit log entries older than 90 days will be permanently deleted.\n" +
                    "This action cannot be undone.");
                confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
                confirm.showAndWait().ifPresent(btn -> {
                    if (btn == ButtonType.OK) {
                        new Thread(() -> {
                            int deleted = DashboardDataService.purgeOldAuditLogs();
                            final int d = deleted;
                            Platform.runLater(() -> {
                                Alert done = new Alert(Alert.AlertType.INFORMATION);
                                done.setTitle("Purge Complete");
                                done.setHeaderText("Audit Log Purge Complete");
                                done.setContentText(d + " old log " +
                                    (d == 1 ? "entry has" : "entries have") + " been removed.");
                                done.showAndWait();
                            });
                        }, "audit-purge").start();
                    }
                });
            });

        // Action 3 — Open audit trail
        HBox auditRow = d.buildMaintActionRow(
            "View Full Audit Trail",
            "Open the complete system-wide activity and change log",
            "#64748b",
            ev -> d.navigateTo(createAuditTrailView()));

        Region sep1 = new Region(); sep1.setPrefHeight(1);
        sep1.setMaxWidth(Double.MAX_VALUE); sep1.setStyle("-fx-background-color:#e2e8f0;");
        Region sep2 = new Region(); sep2.setPrefHeight(1);
        sep2.setMaxWidth(Double.MAX_VALUE); sep2.setStyle("-fx-background-color:#e2e8f0;");

        VBox actionsCard = new VBox(8);
        actionsCard.setPadding(new Insets(18));
        actionsCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");
        actionsCard.getChildren().addAll(actTitle, testRow, sep1, purgeRow, sep2, auditRow);

        // ── Background data loader ────────────────────────────────────────────
        new Thread(() -> {
            boolean isDbOk = DashboardDataService.testDbConnection();

            int empCount  = d.getActualEmployeeCount();
            int openTicks = d.getItTicketCounts()[0];
            int auditCount = DashboardDataService.getAuditLogCount();

            final boolean db  = isDbOk;
            final int emp     = empCount;
            final int audit   = auditCount;
            final int tickets = openTicks;
            Platform.runLater(() -> {
                dbValLbl.setText(db ? "Connected" : "Error");
                dbValLbl.setTextFill(Color.web(db ? "#22c55e" : "#ef4444"));
                empValLbl.setText(String.valueOf(emp));
                logValLbl.setText(String.valueOf(audit));
                tickValLbl.setText(String.valueOf(tickets));
            });
        }, "sys-maint-loader").start();

        layout.getChildren().addAll(header, statsRow, infoRow, actionsCard);
        return layout;
    }

    VBox createAdminSection(String title, String color, java.util.List<ModuleCfg> modules) {
        VBox section = new VBox(12);

        HBox sectionHeader = new HBox(8);
        sectionHeader.setAlignment(Pos.CENTER_LEFT);
        Label dot = new Label("●");
        dot.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        dot.setTextFill(Color.web(color));
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLbl.setTextFill(Color.web("#0f172a"));
        Region sep = new Region();
        sep.setPrefHeight(1); sep.setMaxWidth(Double.MAX_VALUE);
        sep.setStyle("-fx-background-color:" + color + "30;");
        HBox.setHgrow(sep, Priority.ALWAYS);
        sectionHeader.getChildren().addAll(dot, titleLbl, sep);

        HBox cardsRow = new HBox(20);
        cardsRow.setAlignment(Pos.CENTER_LEFT);
        for (ModuleCfg cfg : modules) {
            VBox card = d.createModuleCard(cfg.icon, cfg.title, cfg.description, cfg.color);
            final Runnable action = cfg.onClick;
            card.setOnMouseClicked(e -> action.run());
            cardsRow.getChildren().add(card);
        }

        section.getChildren().addAll(sectionHeader, cardsRow);
        return section;
    }

    void navigateAdminTo(VBox view) {
        d.navigateTo(view);
    }

    int getDepartmentCount() {
        return DashboardDataService.getDepartmentCount();
    }

    VBox buildMaintStatCard(String title, Label valueLbl, String color) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setMinWidth(160);
        card.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:" + color + "40; -fx-border-width:1.5; -fx-border-radius:10;");
        valueLbl.setTextFill(Color.web(color));
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", 12));
        titleLbl.setTextFill(Color.web("#64748b"));
        titleLbl.setWrapText(true);
        card.getChildren().addAll(valueLbl, titleLbl);
        return card;
    }

    VBox buildMaintInfoCard(String heading, String color, String[][] rows) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");
        Label h = new Label(heading);
        h.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        h.setTextFill(Color.web(color));
        card.getChildren().add(h);
        for (String[] r : rows) {
            HBox row = new HBox(10);
            row.setPadding(new Insets(6, 10, 6, 10));
            row.setStyle("-fx-background-color:#f8fafc; -fx-background-radius:6;");
            Label key = new Label(r[0] + ":");
            key.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
            key.setTextFill(Color.web("#475569"));
            key.setMinWidth(155);
            Label val = new Label(r[1]);
            val.setFont(Font.font("Segoe UI", 12));
            val.setTextFill(Color.web("#0f172a"));
            val.setWrapText(true);
            HBox.setHgrow(val, Priority.ALWAYS);
            row.getChildren().addAll(key, val);
            card.getChildren().add(row);
        }
        return card;
    }

    HBox buildMaintActionRow(String title, String desc, String color,
                                     javafx.event.EventHandler<javafx.event.ActionEvent> action) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 4, 8, 4));
        VBox text = new VBox(3);
        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        t.setTextFill(Color.web("#0f172a"));
        Label d = new Label(desc);
        d.setFont(Font.font("Segoe UI", 12));
        d.setTextFill(Color.web("#64748b"));
        text.getChildren().addAll(t, d);
        HBox.setHgrow(text, Priority.ALWAYS);
        Button btn = new Button("Run");
        btn.setStyle("-fx-background-color:" + color + "; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");
        btn.setOnMouseEntered(ev -> btn.setStyle("-fx-background-color:" + color +
            "cc; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;"));
        btn.setOnMouseExited(ev -> btn.setStyle("-fx-background-color:" + color +
            "; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;"));
        btn.setOnAction(action);
        row.getChildren().addAll(text, btn);
        return row;
    }
}
