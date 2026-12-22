package com.motorph.payroll.javafx.dashboard;

import com.motorph.payroll.javafx.AppIcons;
import com.motorph.payroll.javafx.BaseDashboard;
import com.motorph.payroll.model.auth.User;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * System Administrator dashboard with full access across HR, Finance, and IT.
 * Owns only the admin homepage and its helpers; all shared views are inherited
 * from BaseDashboard.
 */
public class AdminDashboard extends BaseDashboard implements RoleDashboard {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AdminDashboard.class);


    public AdminDashboard(User user) {
        super(user);
    }

    @Override public VBox createDashboardContent()   { return buildAdminHomepage(); }
    @Override public String getTabTitle()             { return "Admin Dashboard"; }
    @Override public ImageView getTabIcon()           { return AppIcons.SECURITY.toImageView(16); }
    @Override public String getDashboardTabTitle()    { return getTabTitle(); }
    @Override public ImageView getDashboardTabIcon()  { return getTabIcon(); }

    /**
     * Builds the full Admin homepage:
     *   - Greeting + badge left, 4 mini stat chips right (30-second auto-refresh)
     *   - Four sectioned module groups (HR, Finance, IT, Reports) on the left
     *   - DB-backed Employee Activity Log on the right (20-second auto-refresh)
     *
     * All navigation uses the inherited navigateTo() so back buttons polymorphically
     * return to this Admin dashboard regardless of which shared view was opened.
     */
    private VBox buildAdminHomepage() {
        int[] _s = com.motorph.payroll.service.DashboardDataService.getBatchedAdminStats();
        int totalEmp = _s[0], onLeaveToday = _s[1], openTickets = _s[2], deptCount = _s[3];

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
        Label greetLbl = new Label(tod + ", " + currentUser.getFullName().split(" ")[0] + "!");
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
        VBox sc1 = createMiniStatCard("Employees",      String.valueOf(totalEmp),     AppIcons.TEAM,      "#008080");
        VBox sc2 = createMiniStatCard("On Leave Today", String.valueOf(onLeaveToday), AppIcons.LEAVE,     "#f59e0b");
        VBox sc3 = createMiniStatCard("Open Tickets",   String.valueOf(openTickets),  AppIcons.TARGET,    "#ef4444");
        VBox sc4 = createMiniStatCard("Departments",    String.valueOf(deptCount),    AppIcons.ANALYTICS, "#8b5cf6");

        sc1.setCursor(javafx.scene.Cursor.HAND);
        sc1.setOnMouseClicked(e -> navigateTo(createEmployeeManagementCardWithBack()));
        sc2.setCursor(javafx.scene.Cursor.HAND);
        sc2.setOnMouseClicked(e -> navigateTo(createHRLeaveManagementView()));
        sc3.setCursor(javafx.scene.Cursor.HAND);
        sc3.setOnMouseClicked(e -> navigateTo(createITHelpDeskView("Open")));
        sc4.setCursor(javafx.scene.Cursor.HAND);
        sc4.setOnMouseClicked(e -> navigateTo(createManagementDepartmentReportsView()));
        statsRow.getChildren().addAll(sc1, sc2, sc3, sc4);

        // 30-second auto-refresh for the four stat chips
        try {
            Label _eL = (Label)((HBox)sc1.getChildren().get(0)).getChildren().get(1);
            Label _lL = (Label)((HBox)sc2.getChildren().get(0)).getChildren().get(1);
            Label _tL = (Label)((HBox)sc3.getChildren().get(0)).getChildren().get(1);
            Label _dL = (Label)((HBox)sc4.getChildren().get(0)).getChildren().get(1);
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
        } catch (Exception _ignored) {
            log.error("AdminDashboard: could not wire stat auto-refresh — " + _ignored.getMessage());
        }

        headerRow.getChildren().addAll(greetBox, hSpacer, statsRow);

        HBox mainRow = new HBox(30);
        mainRow.setAlignment(Pos.TOP_LEFT);

        VBox sectionsCol = new VBox(20);
        HBox.setHgrow(sectionsCol, Priority.ALWAYS);

        sectionsCol.getChildren().addAll(
            buildAdminSection("HR & People", "#008080", List.of(
                new ModuleCfg(AppIcons.TEAM,       "Employee Management",
                    "Add, edit, delete, and view employees",        "#008080",
                    () -> { addTransactionToHistory("Employee Management Accessed");
                            navigateTo(createEmployeeManagementCardWithBack()); }),
                new ModuleCfg(AppIcons.ATTENDANCE, "Attendance Tracking",
                    "View and manage all employee attendance",        "#22c55e",
                    () -> { addTransactionToHistory("Attendance Tracking Accessed");
                            navigateTo(createHRAttendanceTrackingView()); }),
                new ModuleCfg(AppIcons.LEAVE,      "Leave Management",
                    "Approve and manage all leave requests",          "#d97706",
                    () -> { addTransactionToHistory("Leave Management Accessed");
                            navigateTo(createHRLeaveManagementView()); })
            )),
            buildAdminSection("Finance & Payroll", "#3b82f6", List.of(
                new ModuleCfg(AppIcons.MONEY,     "Payroll Processing",
                    "Calculate and disburse employee salaries",       "#3b82f6",
                    () -> { addTransactionToHistory("Payroll Processing Accessed");
                            navigateTo(createPayrollProcessingView()); }),
                new ModuleCfg(AppIcons.SETTINGS,  "Payroll Adjustments",
                    "Correct and adjust payroll records",             "#22c55e",
                    () -> { addTransactionToHistory("Payroll Adjustments Accessed");
                            navigateTo(createPayrollAdjustmentsView()); }),
                new ModuleCfg(AppIcons.DOCUMENT,  "Financial Reports",
                    "P&L, balance sheets, financial summaries",       "#8b5cf6",
                    () -> { addTransactionToHistory("Financial Reports Accessed");
                            navigateTo(createFinancialReportsView()); })
            )),
            buildAdminSection("IT & System", "#dc2626", List.of(
                new ModuleCfg(AppIcons.TARGET,    "IT Help Desk",
                    "Manage and resolve all support tickets",         "#3b82f6",
                    () -> { addTransactionToHistory("Help Desk Accessed");
                            navigateTo(createITHelpDeskView(null)); }),
                new ModuleCfg(AppIcons.SECURITY,  "Security & Accounts",
                    "User accounts, credentials, and access control", "#dc2626",
                    () -> { addTransactionToHistory("Security Accessed");
                            navigateTo(createITSecurityView()); }),
                new ModuleCfg(AppIcons.SETTINGS,  "System Maintenance",
                    "System updates, patches, and health checks",     "#d97706",
                    () -> { addTransactionToHistory("System Maintenance Accessed");
                            navigateTo(createSystemMaintenanceView()); })
            )),
            buildAdminSection("Reports & Analytics", "#8b5cf6", List.of(
                new ModuleCfg(AppIcons.ANALYTICS, "Department Reports",
                    "Headcount, attendance, leave & productivity",    "#8b5cf6",
                    () -> { addTransactionToHistory("Department Reports Accessed");
                            navigateTo(createManagementDepartmentReportsView()); }),
                new ModuleCfg(AppIcons.TEAM,      "Employee Directory",
                    "Full directory — name, role, dept, salary",      "#008080",
                    () -> { addTransactionToHistory("Employee Directory Accessed");
                            navigateTo(createUnifiedEmployeeDirectoryView("admin")); }),
                new ModuleCfg(AppIcons.DOCUMENT,  "Audit Trail",
                    "System-wide activity and change logs",           "#64748b",
                    () -> { addTransactionToHistory("Audit Trail Accessed");
                            navigateTo(createAuditTrailView()); })
            ))
        );

        VBox activityPanel = buildActivityPanel();
        mainRow.getChildren().addAll(sectionsCol, activityPanel);
        HBox.setHgrow(activityPanel, Priority.NEVER);
        VBox.setVgrow(activityPanel, Priority.NEVER);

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

    /**
     * Builds a colored section block with a pill-styled header row followed by
     * an HBox of module cards.  Only used by the Admin homepage.
     */
    private VBox buildAdminSection(String title, String color, List<ModuleCfg> modules) {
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
            VBox card = createModuleCard(cfg.icon, cfg.title, cfg.description, cfg.color);
            final Runnable action = cfg.onClick;
            card.setOnMouseClicked(e -> action.run());
            cardsRow.getChildren().add(card);
        }

        section.getChildren().addAll(sectionHeader, cardsRow);
        return section;
    }

    /**
     * Builds the full-height Employee Activity Log panel for the Admin dashboard.
     * Reads ALL employees' actions from system_audit_log (DB-backed),
     * ordered most-recent-first.  Auto-refreshes every 20 seconds.
     */
    private VBox buildActivityPanel() {
        VBox panel = new VBox(0);
        panel.setPrefWidth(300);
        panel.setMaxWidth(300);
        panel.setMinWidth(300);
        panel.setMaxHeight(400);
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
                    dot.setStyle("-fx-background-color:" + getTransactionColor(action) + "; -fx-background-radius:5;");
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

        // Auto-refresh every 20 seconds; stop when panel leaves the scene
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(20), ev -> loadRows.run()));
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();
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

        Button viewAllBtn = new Button("View All Logs");
        viewAllBtn.setMaxWidth(Double.MAX_VALUE);
        viewAllBtn.setStyle(
            "-fx-background-color:#f1f5f9; -fx-text-fill:#3b82f6; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;");
        viewAllBtn.setOnMouseEntered(ev -> viewAllBtn.setStyle(
            "-fx-background-color:#dbeafe; -fx-text-fill:#1d4ed8; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;"));
        viewAllBtn.setOnMouseExited(ev -> viewAllBtn.setStyle(
            "-fx-background-color:#f1f5f9; -fx-text-fill:#3b82f6; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;"));
        viewAllBtn.setOnAction(ev -> navigateTo(createAuditTrailView()));

        panel.getChildren().addAll(headerBar, scroll, viewAllBtn);
        return panel;
    }
}
