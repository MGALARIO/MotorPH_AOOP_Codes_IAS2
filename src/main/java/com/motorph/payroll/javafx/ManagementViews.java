package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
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
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;
import com.motorph.payroll.javafx.BaseDashboard.ModuleCfg;
import com.motorph.payroll.javafx.BaseDashboard.StatCardCfg;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class ManagementViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ManagementViews.class);

    private final BaseDashboard d;

    ManagementViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createManagementDashboard() {
        int teamSize       = d.getActualEmployeeCount();
        int pendingLeaves  = d.getPendingLeaveCount();
        int onLeaveToday   = d.getEmployeesOnLeaveToday();

        java.util.List<StatCardCfg> stats = java.util.List.of(
            new StatCardCfg("Team Members",      String.valueOf(teamSize),      AppIcons.TEAM,     "#008080",
                () -> navigateMgmtView(d.createHRAttendanceTrackingView()),
                () -> String.valueOf(d.getActualEmployeeCount())),
            new StatCardCfg("Pending Approvals", String.valueOf(pendingLeaves), AppIcons.APPROVAL, "#f59e0b",
                () -> navigateMgmtView(d.createHRLeaveManagementView()),
                () -> String.valueOf(d.getPendingLeaveCount())),
            new StatCardCfg("On Leave Today",    String.valueOf(onLeaveToday),  AppIcons.LEAVE,    "#ef4444",
                () -> navigateMgmtView(d.createHRLeaveManagementView()),
                () -> String.valueOf(d.getEmployeesOnLeaveToday()))
        );

        java.util.List<ModuleCfg> modules = java.util.List.of(
            new ModuleCfg(AppIcons.ATTENDANCE, "Team Attendance",
                "Daily attendance & time records",       "#008080",
                () -> { d.addTransactionToHistory("Team Attendance Accessed");
                        navigateMgmtView(d.createHRAttendanceTrackingView()); }),
            new ModuleCfg(AppIcons.APPROVAL,   "Leave Approvals",
                "Review & approve leave requests",       "#f59e0b",
                () -> { d.addTransactionToHistory("Leave Approvals Accessed");
                        navigateMgmtView(d.createHRLeaveManagementView()); }),
            new ModuleCfg(AppIcons.TEAM,       "Employee Directory",
                "View employee records (read-only)",     "#3b82f6",
                () -> { d.addTransactionToHistory("Employee Directory Accessed");
                        d.navigateInCurrentTab(d.createUnifiedEmployeeDirectoryView("management")); }),
            new ModuleCfg(AppIcons.ANALYTICS,  "Department Reports",
                "Headcount, attendance & leave reports", "#8b5cf6",
                () -> { d.addTransactionToHistory("Department Reports Accessed");
                        navigateMgmtView(d.createManagementDepartmentReportsView()); }),
            new ModuleCfg(AppIcons.TARGET,     "Performance Review",
                "Team goals and appraisal tracking",    "#22c55e",
                () -> { d.addTransactionToHistory("Performance Review Accessed");
                        navigateMgmtView(createPerformanceReviewView()); }),
            new ModuleCfg(AppIcons.HELP,       "Help & Support",
                "Access help and submit IT tickets",    "#64748b",
                () -> { d.addTransactionToHistory("Help Accessed");
                        d.navigateInCurrentTab(d.createManagementHelpView()); })
        );

        return d.createRoleCardDashboard("Team & Department Oversight", stats, modules);
    }

    void navigateMgmtView(VBox view) {
        d.navigateTo(view);
    }

    VBox createPerformanceReviewView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Performance Review", "#22c55e");

        // ── Stat cards ────────────────────────────────────────────────────────
        Label reviewedLbl  = new Label("—");
        Label pendingLbl   = new Label("—");
        Label totalLbl     = new Label("—");
        Label excellentLbl = new Label("—");
        for (Label l : new Label[]{reviewedLbl, pendingLbl, totalLbl, excellentLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        HBox statsRow = new HBox(20,
            d.buildMaintStatCard("Reviewed This Period", reviewedLbl,  "#22c55e"),
            d.buildMaintStatCard("Pending Reviews",      pendingLbl,   "#f59e0b"),
            d.buildMaintStatCard("Total Employees",      totalLbl,     "#3b82f6"),
            d.buildMaintStatCard("Excellent Ratings",    excellentLbl, "#8b5cf6"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── Period selector ───────────────────────────────────────────────────
        java.time.LocalDate today = java.time.LocalDate.now();
        int yr  = today.getYear();
        int qtr = (today.getMonthValue() - 1) / 3 + 1;
        java.util.List<String> periodOpts = new java.util.ArrayList<>();
        for (int y = yr - 1; y <= yr + 1; y++)
            for (int q = 1; q <= 4; q++)
                periodOpts.add("Q" + q + " " + y);
        ComboBox<String> periodBox = new ComboBox<>();
        periodBox.getItems().addAll(periodOpts);
        periodBox.setValue("Q" + qtr + " " + yr);
        periodBox.setPrefWidth(120);

        TextField searchFld = new TextField();
        searchFld.setPromptText("Search by name or ID...");
        searchFld.setPrefWidth(220);

        ComboBox<String> deptBox = new ComboBox<>();
        deptBox.getItems().add("All Departments");
        deptBox.setValue("All Departments");
        deptBox.setPrefWidth(180);

        // ── Table ─────────────────────────────────────────────────────────────
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(420);
        table.setStyle("-fx-background-color:white; -fx-background-radius:10;");
        table.setPlaceholder(new Label("No employees found."));

        TableColumn<String[], String> idCol     = new TableColumn<>("ID");
        TableColumn<String[], String> nameCol   = new TableColumn<>("Employee Name");
        TableColumn<String[], String> posCol    = new TableColumn<>("Position");
        TableColumn<String[], String> deptCol   = new TableColumn<>("Department");
        TableColumn<String[], String> ratingCol = new TableColumn<>("Rating");
        TableColumn<String[], String> statusCol = new TableColumn<>("Status");
        idCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 && d.getValue()[0] != null ? d.getValue()[0] : ""));
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 && d.getValue()[1] != null ? d.getValue()[1] : ""));
        posCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 && d.getValue()[2] != null ? d.getValue()[2] : ""));
        deptCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 3 && d.getValue()[3] != null ? d.getValue()[3] : ""));
        ratingCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 4 && d.getValue()[4] != null ? d.getValue()[4] : "—"));
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 5 && d.getValue()[5] != null ? d.getValue()[5] : "Pending"));
        statusCol.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                setStyle("Reviewed".equals(v)
                    ? "-fx-text-fill:#22c55e; -fx-font-weight:bold;"
                    : "-fx-text-fill:#f59e0b; -fx-font-weight:bold;");
            }
        });
        table.getColumns().addAll(idCol, nameCol, posCol, deptCol, ratingCol, statusCol);

        javafx.collections.ObservableList<String[]> masterData =
            javafx.collections.FXCollections.observableArrayList();
        javafx.collections.transformation.FilteredList<String[]> filtered =
            new javafx.collections.transformation.FilteredList<>(masterData, p -> true);
        javafx.collections.transformation.SortedList<String[]> sorted =
            new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        Label countLbl = new Label("0 employees");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        Runnable applyFilter = () -> {
            String q    = searchFld.getText() == null ? "" : searchFld.getText().toLowerCase().trim();
            String dept = deptBox.getValue();
            boolean allDepts = dept == null || "All Departments".equals(dept);
            filtered.setPredicate(r -> {
                boolean matchSearch = q.isEmpty()
                    || (r.length > 0 && r[0] != null && r[0].toLowerCase().contains(q))
                    || (r.length > 1 && r[1] != null && r[1].toLowerCase().contains(q));
                boolean matchDept = allDepts
                    || (r.length > 3 && r[3] != null && r[3].equals(dept));
                return matchSearch && matchDept;
            });
            countLbl.setText("Showing " + filtered.size() + " of " + masterData.size() + " employees");
        };
        searchFld.textProperty().addListener((obs, ov, nv) -> applyFilter.run());
        deptBox.valueProperty().addListener((obs, ov, nv) -> applyFilter.run());

        // ── Data loader ───────────────────────────────────────────────────────
        Runnable[] reloadRef = {null};
        reloadRef[0] = () -> {
            String period = periodBox.getValue();
            if (period == null) return;
            new Thread(() -> {
                DashboardDataService.ensurePerformanceReviewsTable();
                java.util.List<String[]> rows = DashboardDataService.getPerformanceReviewRows(period);
                final java.util.List<String[]> finalRows = rows;
                Platform.runLater(() -> {
                    masterData.setAll(finalRows);
                    applyFilter.run();
                    long rev = finalRows.stream()
                        .filter(r -> r.length > 5 && "Reviewed".equals(r[5])).count();
                    long exc = finalRows.stream()
                        .filter(r -> r.length > 4 && "Excellent".equals(r[4])).count();
                    reviewedLbl.setText(String.valueOf(rev));
                    pendingLbl.setText(String.valueOf(finalRows.size() - rev));
                    totalLbl.setText(String.valueOf(finalRows.size()));
                    excellentLbl.setText(String.valueOf(exc));
                });
            }, "perf-review-loader").start();
        };
        periodBox.valueProperty().addListener((obs, ov, nv) -> reloadRef[0].run());

        // ── Load departments + auto-select the reviewer's own department ──────
        new Thread(() -> {
            java.util.List<String> depts = new java.util.ArrayList<>();
            depts.add("All Departments");
            depts.addAll(DashboardDataService.getDepartmentNames());
            String userDept = DashboardDataService.getEmployeeDepartmentName(d.currentUser.getEmployeeId());
            final java.util.List<String> finalDepts = depts;
            final String finalUserDept = userDept;
            Platform.runLater(() -> {
                deptBox.getItems().setAll(finalDepts);
                deptBox.setValue(finalUserDept != null && finalDepts.contains(finalUserDept)
                    ? finalUserDept : "All Departments");
            });
        }, "dept-loader").start();

        // ── Write / Edit Review button ─────────────────────────────────────────
        Button writeBtn = new Button("\u270e  Write / Edit Review");
        writeBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;");
        writeBtn.setOnMouseEntered(ev -> writeBtn.setStyle(
            "-fx-background-color:#16a34a; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;"));
        writeBtn.setOnMouseExited(ev -> writeBtn.setStyle(
            "-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;"));
        writeBtn.setOnAction(ev -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                d.showAlert("Select Employee",
                    "Please click an employee row in the table first.");
                return;
            }
            boolean isEdit = sel.length > 5 && "Reviewed".equals(sel[5]);
            showPerformanceReviewDialog(sel[0], sel[1],
                periodBox.getValue(), isEdit, reloadRef[0]);
        });

        Label pLbl = new Label("Period:");
        pLbl.setFont(Font.font("Segoe UI", 13));
        pLbl.setTextFill(Color.web("#334155"));
        Label dLbl = new Label("Department:");
        dLbl.setFont(Font.font("Segoe UI", 13));
        dLbl.setTextFill(Color.web("#334155"));
        Region fSpacer = new Region();
        HBox.setHgrow(fSpacer, Priority.ALWAYS);
        HBox filterBar = new HBox(12, searchFld, fSpacer, dLbl, deptBox, pLbl, periodBox, writeBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        layout.getChildren().addAll(header, statsRow, filterBar, table, countLbl);
        reloadRef[0].run();
        return layout;
    }

    void showPerformanceReviewDialog(String empId, String empName,
                                              String period, boolean isEdit,
                                              Runnable reload) {
        ComboBox<String> ratingBox = new ComboBox<>();
        ratingBox.getItems().addAll("Excellent", "Good", "Satisfactory",
            "Needs Improvement", "Unsatisfactory");
        ratingBox.setPromptText("Select rating");
        ratingBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Integer> attBox  = new ComboBox<>();
        ComboBox<Integer> prodBox = new ComboBox<>();
        ComboBox<Integer> teamBox = new ComboBox<>();
        attBox.getItems().addAll(1, 2, 3, 4, 5);  attBox.setMaxWidth(Double.MAX_VALUE);
        prodBox.getItems().addAll(1, 2, 3, 4, 5); prodBox.setMaxWidth(Double.MAX_VALUE);
        teamBox.getItems().addAll(1, 2, 3, 4, 5); teamBox.setMaxWidth(Double.MAX_VALUE);

        TextArea commentArea = new TextArea();
        commentArea.setPromptText("Performance observations and comments...");
        commentArea.setPrefRowCount(3); commentArea.setWrapText(true);
        TextArea goalsArea = new TextArea();
        goalsArea.setPromptText("Goals and expectations for next period...");
        goalsArea.setPrefRowCount(3); goalsArea.setWrapText(true);

        if (isEdit) {
            String[] rev = DashboardDataService.getPerformanceReview(empId, period);
            if (rev != null) {
                ratingBox.setValue(rev[0]);
                int a = Integer.parseInt(rev[1]);
                int p = Integer.parseInt(rev[2]);
                int t = Integer.parseInt(rev[3]);
                if (a > 0) attBox.setValue(a);
                if (p > 0) prodBox.setValue(p);
                if (t > 0) teamBox.setValue(t);
                if (rev[4] != null) commentArea.setText(rev[4]);
                if (rev[5] != null) goalsArea.setText(rev[5]);
            }
        }

        GridPane form = new GridPane();
        form.setHgap(14); form.setVgap(10);
        String[] fLabels = {"Overall Rating *", "Attendance (1–5)",
            "Productivity (1–5)", "Teamwork (1–5)", "Comments", "Goals"};
        javafx.scene.Node[] fFields = {ratingBox, attBox, prodBox, teamBox,
            commentArea, goalsArea};
        for (int i = 0; i < fLabels.length; i++) {
            Label lbl = new Label(fLabels[i]);
            lbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
            lbl.setTextFill(Color.web("#475569"));
            form.add(lbl, 0, i);
            form.add(fFields[i], 1, i);
            GridPane.setHgrow(fFields[i], Priority.ALWAYS);
        }
        javafx.scene.layout.ColumnConstraints labelCol =
            new javafx.scene.layout.ColumnConstraints(130);
        javafx.scene.layout.ColumnConstraints fieldCol =
            new javafx.scene.layout.ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labelCol, fieldCol);

        Button submitBtn = new Button(isEdit ? "Update Review" : "Submit Review");
        submitBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 22; -fx-background-radius:6; -fx-cursor:hand;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;");

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle((isEdit ? "Edit" : "New") +
            " Review \u2014 " + empName + "  (" + period + ")");
        dialog.setResizable(false);
        cancelBtn.setOnAction(e -> dialog.close());
        submitBtn.setOnAction(e -> {
            if (ratingBox.getValue() == null) {
                d.showAlert("Required", "Please select an overall rating.");
                return;
            }
            final String rating  = ratingBox.getValue();
            final int    att     = attBox.getValue()  != null ? attBox.getValue()  : 0;
            final int    prod    = prodBox.getValue() != null ? prodBox.getValue() : 0;
            final int    team    = teamBox.getValue() != null ? teamBox.getValue() : 0;
            final String comment = commentArea.getText();
            final String goals   = goalsArea.getText();
            new Thread(() -> {
                DashboardDataService.savePerformanceReview(isEdit, rating, att, prod,
                    team, comment, goals, d.currentUser.getEmployeeId(), empId, period);
                Platform.runLater(() -> { dialog.close(); reload.run(); });
            }, "review-save").start();
        });

        Region btnSpacer = new Region(); HBox.setHgrow(btnSpacer, Priority.ALWAYS);
        HBox btnRow = new HBox(10, btnSpacer, cancelBtn, submitBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        Label dlgTitle = new Label((isEdit ? "Edit" : "New") + " Performance Review");
        dlgTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        dlgTitle.setTextFill(Color.web("#22c55e"));
        Label empInfo = new Label(
            "Employee: " + empName + "  (ID: " + empId + ")   \u2022   Period: " + period);
        empInfo.setFont(Font.font("Segoe UI", 12));
        empInfo.setTextFill(Color.web("#64748b"));

        VBox root = new VBox(14, dlgTitle, empInfo, form, btnRow);
        root.setPadding(new Insets(24, 28, 24, 28));
        root.setStyle("-fx-background-color:#f8fafc;");
        root.setPrefWidth(500);
        dialog.setScene(new Scene(root));
        dialog.showAndWait();
    }
}
