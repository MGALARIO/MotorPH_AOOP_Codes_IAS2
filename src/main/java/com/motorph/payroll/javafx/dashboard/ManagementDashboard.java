package com.motorph.payroll.javafx.dashboard;

import com.motorph.payroll.javafx.AppIcons;
import com.motorph.payroll.javafx.BaseDashboard;
import com.motorph.payroll.model.auth.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

/**
 * Management dashboard (Managers, Directors, Team Leads, Supervisors).
 * Owns only the management homepage and the Help & Support sub-view;
 * all shared views (attendance, leave) are inherited from BaseDashboard.
 * Navigation uses the inherited navigateTo() so back buttons return here
 * polymorphically regardless of which shared view was opened.
 */
public class ManagementDashboard extends BaseDashboard implements RoleDashboard {

    public ManagementDashboard(User user) {
        super(user);
    }

    @Override public VBox createDashboardContent()   { return buildManagementHomepage(); }
    @Override public String getTabTitle()             { return "Management Dashboard"; }
    @Override public ImageView getTabIcon()           { return AppIcons.TEAM.toImageView(16); }
    @Override public String getDashboardTabTitle()    { return getTabTitle(); }
    @Override public ImageView getDashboardTabIcon()  { return getTabIcon(); }

    /**
     * Returns true if this management user holds a senior/executive-level position.
     * Philippine standard: Directors, VPs, and General Managers have strategic
     * oversight authority beyond day-to-day team management.
     */
    private boolean isExecutive() {
        String pos = currentUser.getPositionTitle();
        if (pos == null) return false;
        String p = pos.toLowerCase();
        return p.contains("director")      || p.contains("vice president") ||
               p.contains("vp ")          || p.equals("vp") ||
               p.contains("general manager") || p.contains("country manager") ||
               p.contains("senior manager")  || p.contains("senior director");
    }

    private VBox buildManagementHomepage() {
        int[] _ms = com.motorph.payroll.service.DashboardDataService.getBatchedHRStats();
        int teamSize = _ms[0], onLeaveToday = _ms[1], pendingLeaves = _ms[4];

        List<StatCardCfg> stats = List.of(
            new StatCardCfg("Team Members",      String.valueOf(teamSize),      AppIcons.TEAM,     "#008080",
                () -> navigateTo(createHRAttendanceTrackingView()),
                () -> String.valueOf(getActualEmployeeCount())),
            new StatCardCfg("Pending Approvals", String.valueOf(pendingLeaves), AppIcons.APPROVAL, "#f59e0b",
                () -> navigateTo(createHRLeaveManagementView()),
                () -> String.valueOf(getPendingLeaveCount())),
            new StatCardCfg("On Leave Today",    String.valueOf(onLeaveToday),  AppIcons.LEAVE,    "#ef4444",
                () -> navigateTo(createHRLeaveManagementView()),
                () -> String.valueOf(getEmployeesOnLeaveToday()))
        );

        List<ModuleCfg> modules = new java.util.ArrayList<>(List.of(
            new ModuleCfg(AppIcons.ATTENDANCE, "Team Attendance",
                "Daily attendance & time records",       "#008080",
                () -> { addTransactionToHistory("Team Attendance Accessed");
                        navigateTo(createHRAttendanceTrackingView()); }),
            new ModuleCfg(AppIcons.APPROVAL,   "Leave Approvals",
                "Review & approve leave requests",       "#f59e0b",
                () -> { addTransactionToHistory("Leave Approvals Accessed");
                        navigateTo(createHRLeaveManagementView()); }),
            new ModuleCfg(AppIcons.TEAM,       "Employee Directory",
                "View employee records (read-only)",     "#3b82f6",
                () -> { addTransactionToHistory("Employee Directory Accessed");
                        navigateInCurrentTab(createUnifiedEmployeeDirectoryView("management")); }),
            new ModuleCfg(AppIcons.ANALYTICS,  "Department Reports",
                "Headcount, attendance & leave reports", "#8b5cf6",
                () -> { addTransactionToHistory("Department Reports Accessed");
                        navigateTo(createManagementDepartmentReportsView()); }),
            new ModuleCfg(AppIcons.TARGET,     "Performance Review",
                "Team goals and appraisal tracking",    "#22c55e",
                () -> { addTransactionToHistory("Performance Review Accessed");
                        navigateTo(createPerformanceReviewView()); }),
            new ModuleCfg(AppIcons.HELP,       "Help & Support",
                "Access help and submit IT tickets",    "#64748b",
                () -> { addTransactionToHistory("Help Accessed");
                        navigateInCurrentTab(buildManagementHelpView()); })
        ));

        if (isExecutive()) {
            modules.add(new ModuleCfg(AppIcons.ANALYTICS, "Strategic Planning",
                "Workforce planning & long-term goals",  "#0891b2",
                () -> { addTransactionToHistory("Strategic Planning Accessed");
                        navigateTo(createManagementDepartmentReportsView()); }));
            modules.add(new ModuleCfg(AppIcons.GLOBE, "Executive Reports",
                "Company-wide KPIs & payroll summaries", "#7c3aed",
                () -> { addTransactionToHistory("Executive Reports Accessed");
                        navigateTo(createManagementDepartmentReportsView()); }));
        }

        String title = isExecutive()
            ? "Executive Management Dashboard"
            : "Team & Department Oversight";
        return createRoleCardDashboard(title, stats, modules);
    }

    /**
     * Builds the Management Help & Support page: stats bar, quick contacts,
     * ticket submit form, and ticket history table.
     * Back button returns polymorphically to this Management dashboard.
     */
    private VBox buildManagementHelpView() {
        String empId   = currentUser.getEmployeeId();
        String empName = currentUser.getFullName();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("← Back", "Help & Support — Management Portal", "#008080");
        Button backBtn = (Button) header.getChildren().get(0);
        // Polymorphic back: returns to this Management dashboard
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        HBox statsBar = new HBox(14);
        statsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshStats = () -> {
            statsBar.getChildren().clear();
            int[] stats = com.motorph.payroll.service.DashboardDataService.getItTicketStats(empId);
            statsBar.getChildren().addAll(
                createItStatChip("My Open",         String.valueOf(stats[0]), "#ef4444"),
                createItStatChip("In Progress",     String.valueOf(stats[1]), "#f59e0b"),
                createItStatChip("Resolved/Closed", String.valueOf(stats[2]), "#22c55e"),
                createItStatChip("Team Open",       String.valueOf(stats[3]), "#3b82f6"));
        };
        refreshStats.run();

        VBox contactsCard = new VBox(10);
        contactsCard.setPadding(new Insets(14, 20, 14, 20));
        contactsCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#d1fae5; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");
        Label contactsTitle = new Label("Quick Escalation Contacts");
        contactsTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        contactsTitle.setTextFill(Color.web("#065f46"));
        HBox contactsRow = new HBox(40);
        contactsRow.setAlignment(Pos.CENTER_LEFT);
        contactsRow.getChildren().addAll(
            createContactItem("HR Department",    "hr@motorph.com",      "(02) 8123-4567"),
            createContactItem("IT Support",       "support@motorph.com", "(02) 8765-4321"),
            createContactItem("Finance / Payroll","finance@motorph.com", "(02) 8234-5678"),
            createContactItem("Business Hours",   "Mon–Fri: 8AM – 6PM", "Sat: 9AM – 3PM")
        );
        contactsCard.getChildren().addAll(contactsTitle, contactsRow);

        VBox formCard = new VBox(12);
        formCard.setPadding(new Insets(20));
        formCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#bfdbfe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        Label formTitle = new Label("Submit Support Ticket");
        formTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        formTitle.setTextFill(Color.web("#1e40af"));

        GridPane formGrid = new GridPane();
        formGrid.setHgap(14); formGrid.setVgap(10);

        Label scopeLbl = new Label("Scope:");
        scopeLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> scopeBox = new ComboBox<>();
        scopeBox.getItems().addAll("Individual", "Team / Group");
        scopeBox.setValue("Individual"); scopeBox.setPrefWidth(160);

        Label deptLbl = new Label("Department:");
        deptLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> deptBox = new ComboBox<>();
        deptBox.setPrefWidth(200);
        deptBox.setDisable(true); deptBox.setOpacity(0.4);
        deptBox.getItems().addAll(
            com.motorph.payroll.service.DashboardDataService.getDepartmentsFromEmployeeTable());
        if (deptBox.getItems().isEmpty())
            deptBox.getItems().addAll("Human Resources","IT","Finance","Operations","Marketing");
        deptBox.setValue(deptBox.getItems().get(0));

        scopeBox.setOnAction(e -> {
            boolean isTeam = "Team / Group".equals(scopeBox.getValue());
            deptBox.setDisable(!isTeam);
            deptBox.setOpacity(isTeam ? 1.0 : 0.4);
            formTitle.setText(isTeam ? "Submit Team / Group Ticket" : "Submit Support Ticket");
        });

        Label catLbl = new Label("Category:");
        catLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> catBox = new ComboBox<>();
        catBox.getItems().addAll("System Access Request","Report Access","Payroll System",
            "Software Issue","Hardware Issue","Network","Password Reset",
            "Escalation","Budget System","Email","Other");
        catBox.setValue("System Access Request"); catBox.setPrefWidth(200);

        Label priLbl = new Label("Priority:");
        priLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> priBox = new ComboBox<>();
        priBox.getItems().addAll("Critical","High","Medium","Low");
        priBox.setValue("High"); priBox.setPrefWidth(120);

        Label subjLbl = new Label("Subject:");
        subjLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField subjField = new TextField();
        subjField.setPromptText("Brief description of the issue or request…");
        GridPane.setColumnSpan(subjField, 3); GridPane.setHgrow(subjField, Priority.ALWAYS);

        Label descLbl = new Label("Description:");
        descLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextArea descArea = new TextArea();
        descArea.setPromptText("Provide details — affected systems, urgency, business impact, affected team members…");
        descArea.setPrefRowCount(3); descArea.setWrapText(true);
        GridPane.setColumnSpan(descArea, 3); GridPane.setHgrow(descArea, Priority.ALWAYS);

        formGrid.add(scopeLbl, 0, 0); formGrid.add(scopeBox,  1, 0);
        formGrid.add(deptLbl,  2, 0); formGrid.add(deptBox,   3, 0);
        formGrid.add(catLbl,   0, 1); formGrid.add(catBox,    1, 1);
        formGrid.add(priLbl,   2, 1); formGrid.add(priBox,    3, 1);
        formGrid.add(subjLbl,  0, 2); formGrid.add(subjField, 1, 2);
        formGrid.add(descLbl,  0, 3); formGrid.add(descArea,  1, 3);

        HBox submitBar = new HBox(10);
        submitBar.setAlignment(Pos.CENTER_RIGHT);
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-padding:8 16; -fx-background-radius:6;");
        clearBtn.setOnAction(e -> {
            scopeBox.setValue("Individual");
            deptBox.setDisable(true); deptBox.setOpacity(0.4);
            catBox.setValue("System Access Request"); priBox.setValue("High");
            subjField.clear(); descArea.clear();
            formTitle.setText("Submit Support Ticket");
        });
        Button submitBtn = new Button("Submit Ticket");
        submitBtn.setStyle("-fx-background-color:#008080; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:9 24; -fx-background-radius:6;");
        submitBar.getChildren().addAll(clearBtn, submitBtn);
        formCard.getChildren().addAll(formTitle, formGrid, submitBar);

        Label histLbl = new Label("My Ticket History");
        histLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        histLbl.setTextFill(Color.web("#0f172a"));

        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        Label filterLbl = new Label("Status:");
        filterLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All","Open","In Progress","Resolved","Closed");
        statusFilter.setValue("All"); statusFilter.setPrefWidth(120);
        Label scopeFilterLbl = new Label("Scope:");
        scopeFilterLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> scopeFilter = new ComboBox<>();
        scopeFilter.getItems().addAll("All","Individual","Team / Group");
        scopeFilter.setValue("All"); scopeFilter.setPrefWidth(130);
        Button refreshHistBtn = new Button("⟳ Refresh");
        refreshHistBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        filterRow.getChildren().addAll(filterLbl, statusFilter, scopeFilterLbl, scopeFilter, refreshHistBtn);

        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(260);

        TableColumn<String[], String> cNo    = new TableColumn<>("Ticket No");
        TableColumn<String[], String> cScope = new TableColumn<>("Scope");
        TableColumn<String[], String> cDept  = new TableColumn<>("Department");
        TableColumn<String[], String> cCat   = new TableColumn<>("Category");
        TableColumn<String[], String> cPri   = new TableColumn<>("Priority");
        TableColumn<String[], String> cSubj  = new TableColumn<>("Subject");
        TableColumn<String[], String> cStat  = new TableColumn<>("Status");
        TableColumn<String[], String> cDate  = new TableColumn<>("Submitted");
        TableColumn<String[], String> cRes   = new TableColumn<>("Resolution");

        cNo.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cScope.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cCat.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cPri.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cSubj.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        cDate.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
        cRes.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));

        cScope.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                boolean isTeam = "Team".equals(v) || v.contains("Team");
                setText(v);
                setStyle(isTeam
                    ? "-fx-text-fill:#1d4ed8; -fx-font-weight:bold; -fx-alignment:CENTER;"
                    : "-fx-text-fill:#6b7280; -fx-alignment:CENTER;");
            }
        });
        cPri.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Critical".equals(v)?"#b91c1c":"High".equals(v)?"#ef4444":"Medium".equals(v)?"#f59e0b":"#22c55e";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v)?"#ef4444":"In Progress".equals(v)?"#f59e0b":
                    ("Resolved".equals(v)||"Closed".equals(v))?"#22c55e":"#6b7280";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        table.getColumns().addAll(cNo, cScope, cDept, cCat, cPri, cSubj, cStat, cDate, cRes);

        Runnable loadHistory = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                .getItTicketHistory(empId, statusFilter.getValue(), scopeFilter.getValue());
            table.getItems().setAll(rows);
            if (rows.isEmpty())
                table.setPlaceholder(new Label("No tickets found. Submit your first ticket above."));
            refreshStats.run();
        };
        loadHistory.run();
        refreshHistBtn.setOnAction(e -> loadHistory.run());
        statusFilter.setOnAction(e -> loadHistory.run());
        scopeFilter.setOnAction(e -> loadHistory.run());

        submitBtn.setOnAction(e -> {
            String scope       = scopeBox.getValue().contains("Team") ? "Team" : "Individual";
            String dept        = "Team".equals(scope) ? deptBox.getValue() : null;
            String category    = catBox.getValue();
            String priority    = priBox.getValue();
            String subject     = subjField.getText().trim();
            String description = descArea.getText().trim();
            if (subject.isEmpty()) {
                showAlert("Subject Required", "Please enter a subject for your support ticket.");
                return;
            }
            String ticketNo = com.motorph.payroll.service.DashboardDataService.submitItTicket(
                empId, empName, scope, dept, category, priority, subject,
                description.isEmpty() ? null : description);
            if (ticketNo != null) {
                clearBtn.fire();
                loadHistory.run();
                showAlert("Ticket Submitted",
                    ticketNo + " submitted successfully.\n\n" +
                    ("Team".equals(scope)
                        ? "Group ticket for " + dept + " sent to IT team."
                        : "Our IT team will review it shortly.") +
                    "\nTrack status in the ticket history below.");
            } else {
                showAlert("Error", "Could not submit ticket. Please try again.");
            }
        });

        // Auto-refresh history every 10 seconds; stop when view leaves the scene
        javafx.animation.Timeline mgmtHelpTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> loadHistory.run()));
        mgmtHelpTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        mgmtHelpTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) mgmtHelpTimer.stop(); });

        layout.getChildren().addAll(header, statsBar, contactsCard, formCard, histLbl, filterRow, table);
        return layout;
    }
}
