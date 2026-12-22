package com.motorph.payroll.javafx;

import com.motorph.payroll.model.auth.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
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
import java.util.List;
import java.time.Duration;
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class HelpViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HelpViews.class);

    private final BaseDashboard d;

    HelpViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createManagementHelpView() {
        String empId   = d.currentUser.getEmployeeId();
        String empName = d.currentUser.getFullName();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("← Back", "Help & Support — Management Portal", "#008080");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        HBox statsBar = new HBox(14);
        statsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshStats = () -> {
            statsBar.getChildren().clear();
            int[] sc = com.motorph.payroll.service.DashboardDataService.getItTicketStats(empId);
            statsBar.getChildren().addAll(
                d.createItStatChip("My Open",         String.valueOf(sc[0]), "#ef4444"),
                d.createItStatChip("In Progress",     String.valueOf(sc[1]), "#f59e0b"),
                d.createItStatChip("Resolved/Closed", String.valueOf(sc[2]), "#22c55e"),
                d.createItStatChip("Team Open",       String.valueOf(sc[3]), "#3b82f6"));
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
        java.util.List<String> depts = com.motorph.payroll.service.DashboardDataService.getDepartmentsFromEmployeeTable();
        if (!depts.isEmpty()) deptBox.getItems().addAll(depts);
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
        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        filterRow.getChildren().addAll(filterLbl, statusFilter, scopeFilterLbl, scopeFilter, refreshBtn);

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
            try {
                String sv = statusFilter.getValue();
                String sc = scopeFilter.getValue();
                java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                    .getItTicketHistory(empId, sv, sc);
                table.getItems().setAll(rows);
                if (rows.isEmpty())
                    table.setPlaceholder(new Label("No tickets found. Submit your first ticket above."));
            } catch (Exception ex) {
                table.setPlaceholder(new Label("Could not load history: " + ex.getMessage()));
            }
            refreshStats.run();
        };
        loadHistory.run();
        refreshBtn.setOnAction(e -> loadHistory.run());
        statusFilter.setOnAction(e -> loadHistory.run());
        scopeFilter.setOnAction(e -> loadHistory.run());

        // Submit action: supports both Individual and Team scopes
        submitBtn.setOnAction(e -> {
            String scope       = scopeBox.getValue().contains("Team") ? "Team" : "Individual";
            String dept        = "Team".equals(scope) ? deptBox.getValue() : null;
            String category    = catBox.getValue();
            String priority    = priBox.getValue();
            String subject     = subjField.getText().trim();
            String description = descArea.getText().trim();
            if (subject.isEmpty()) {
                d.showAlert("Subject Required", "Please enter a subject for your support ticket.");
                return;
            }
            String ticketNo = com.motorph.payroll.service.DashboardDataService
                .submitItTicket(empId, empName, scope, dept, category, priority, subject,
                    description.isEmpty() ? null : description);
            if (ticketNo != null) {
                clearBtn.fire();
                loadHistory.run();
                d.showAlert("Ticket Submitted",
                    ticketNo + " submitted successfully.\n\n" +
                    ("Team".equals(scope)
                        ? "Group ticket for " + dept + " sent to IT team."
                        : "Our IT team will review it shortly.") +
                    "\nTrack status in the ticket history below.");
            } else {
                d.showAlert("Error", "Could not submit ticket. Please try again.");
            }
        });

        javafx.animation.Timeline mgmtHelpTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> loadHistory.run()));
        mgmtHelpTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        mgmtHelpTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) mgmtHelpTimer.stop(); });

        layout.getChildren().addAll(header, statsBar, contactsCard, formCard, histLbl, filterRow, table);
        return layout;
    }

    VBox createContactItem(String dept, String email, String phone) {
        VBox box = new VBox(2);
        Label deptLbl = new Label(dept);
        deptLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        deptLbl.setTextFill(Color.web("#065f46"));
        Label emailLbl = new Label(email);
        emailLbl.setFont(Font.font("Segoe UI", 11));
        emailLbl.setTextFill(Color.web("#374151"));
        Label phoneLbl = new Label(phone);
        phoneLbl.setFont(Font.font("Segoe UI", 11));
        phoneLbl.setTextFill(Color.web("#6b7280"));
        box.getChildren().addAll(deptLbl, emailLbl, phoneLbl);
        return box;
    }

    void showPasswordManagementDialog() {
        try {
            Stage passwordStage = new Stage();
            passwordStage.initStyle(StageStyle.DECORATED); // enables OS minimize button
            passwordStage.setTitle("Password Management - MotorPH");
            passwordStage.setWidth(450);
            passwordStage.setHeight(550);
            passwordStage.setResizable(false);

            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setFitToWidth(true);
            scrollPane.setStyle("-fx-background-color: #f8f9fa;");

            VBox layout = new VBox(12);
            layout.setPadding(new Insets(20));
            layout.setAlignment(Pos.TOP_CENTER);
            layout.setStyle("-fx-background-color: #f8f9fa;");

            Label titleLabel = new Label("Password Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            Label subtitleLabel = new Label("Reset your account password");
            subtitleLabel.setFont(Font.font("Segoe UI", 13));
            subtitleLabel.setTextFill(Color.web("#6c757d"));

            Label employeeLabel = new Label("Employee: " + d.currentUser.getFullName()
                + "  (ID: " + d.currentUser.getUsername() + ")");
            employeeLabel.setFont(Font.font("Segoe UI", 12));
            employeeLabel.setTextFill(Color.web("#495057"));

            Separator separator = new Separator();
            separator.setStyle("-fx-background-color: #dee2e6;");
            VBox.setMargin(separator, new Insets(10, 0, 10, 0));

            Label currentPwdLabel = new Label("Current Password:");
            currentPwdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            PasswordField currentPwdField = new PasswordField();
            currentPwdField.setPromptText("Enter your current password");
            currentPwdField.setPrefWidth(350);
            currentPwdField.setStyle("-fx-background-color: white; -fx-border-color: #ced4da; "
                + "-fx-border-radius: 5; -fx-padding: 8;");

            Label newPwdLabel = new Label("New Password:");
            newPwdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            PasswordField newPwdField = new PasswordField();
            newPwdField.setPromptText("Min 8 chars, uppercase, lowercase, number, special char");
            newPwdField.setPrefWidth(350);
            newPwdField.setStyle("-fx-background-color: white; -fx-border-color: #ced4da; "
                + "-fx-border-radius: 5; -fx-padding: 8;");

            Label confirmPwdLabel = new Label("Confirm New Password:");
            confirmPwdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            PasswordField confirmPwdField = new PasswordField();
            confirmPwdField.setPromptText("Re-enter new password");
            confirmPwdField.setPrefWidth(350);
            confirmPwdField.setStyle("-fx-background-color: white; -fx-border-color: #ced4da; "
                + "-fx-border-radius: 5; -fx-padding: 8;");

            Label noteLabel = new Label("New password must be at least 8 characters and include an uppercase letter, lowercase letter, number, and special character (e.g. Password@123).");
            noteLabel.setFont(Font.font("Segoe UI", 11));
            noteLabel.setTextFill(Color.web("#6c757d"));
            noteLabel.setWrapText(true);

            HBox buttonBox = new HBox(15);
            buttonBox.setAlignment(Pos.CENTER);
            buttonBox.setPadding(new Insets(20, 0, 10, 0));

            Button resetBtn = new Button("Reset Password");
            resetBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            resetBtn.setMinWidth(140);
            resetBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            resetBtn.setOnMouseEntered(e -> resetBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            resetBtn.setOnMouseExited(e -> resetBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            Button cancelBtn = new Button("Cancel");
            cancelBtn.setFont(Font.font("Segoe UI", 13));
            cancelBtn.setMinWidth(100);
            cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle("-fx-background-color: #5a6268; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            resetBtn.setOnAction(e -> {
                String currentPwd = currentPwdField.getText();
                String newPwd     = newPwdField.getText();
                String confirmPwd = confirmPwdField.getText();

                if (currentPwd.isEmpty() || newPwd.isEmpty() || confirmPwd.isEmpty()) {
                    d.showAlert("Error", "Please fill in all password fields.");
                    return;
                }

                // Verify current password
                com.motorph.payroll.model.auth.User verified =
                    com.motorph.payroll.service.impl.AuthenticationServiceImpl.getInstance()
                        .authenticate(d.currentUser.getEmployeeId(), currentPwd);
                if (verified == null) {
                    d.showAlert("Error", "Current password is incorrect.");
                    return;
                }

                // Enforce complexity on new password
                if (!com.motorph.payroll.service.impl.AuthenticationServiceImpl.meetsComplexity(newPwd)) {
                    d.showAlert("Error", "New password must be at least 8 characters and include an uppercase letter, lowercase letter, number, and special character.");
                    return;
                }
                if (!newPwd.equals(confirmPwd)) {
                    d.showAlert("Error", "New password and confirmation do not match.");
                    return;
                }

                // Save to DB with BCrypt hash
                String empId = d.currentUser.getEmployeeId();
                boolean saved = com.motorph.payroll.service.DashboardDataService
                    .resetUserPassword(empId, newPwd, empId);
                if (!saved) {
                    // No custom credential row yet - create one
                    saved = com.motorph.payroll.service.DashboardDataService
                        .createUserAccount(empId, d.currentUser.getFullName(), newPwd, empId);
                }

                if (saved) {
                    d.currentUser.setPassword(newPwd); // keep in-memory session in sync
                    d.addTransactionToHistory("Password Changed");
                    d.showAlert("Success",
                        "Password has been reset successfully!\n\nPlease use your new password for future logins.");
                    passwordStage.close();
                } else {
                    d.showAlert("Error", "Could not save the new password. Please contact IT support.");
                }
            });

            cancelBtn.setOnAction(e -> {
                d.addTransactionToHistory("Password Change Cancelled");
                passwordStage.close();
            });

            buttonBox.getChildren().addAll(resetBtn, cancelBtn);

            layout.getChildren().addAll(
                titleLabel,
                subtitleLabel,
                employeeLabel,
                separator,
                currentPwdLabel, currentPwdField,
                newPwdLabel,     newPwdField,
                confirmPwdLabel, confirmPwdField,
                noteLabel,
                buttonBox
            );

            scrollPane.setContent(layout);
            passwordStage.setScene(new Scene(scrollPane));
            passwordStage.centerOnScreen();
            passwordStage.show();

        } catch (Exception e) {
            d.showAlert("Error", "Could not open Password Management: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    VBox createEmployeeHelpView() {
        String empId   = d.currentUser.getEmployeeId();
        String empName = d.currentUser.getFullName();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("← Back", "Help & Support Centre", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateBackToEmployeeSelfService());

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color:transparent;");

        // ═══════════════════════════════════════════════════════════════
        // TAB 1 — IT Support
        // ═══════════════════════════════════════════════════════════════
        VBox itTab = new VBox(14);
        itTab.setPadding(new Insets(16, 0, 0, 0));

        HBox itStatsBar = new HBox(14);
        itStatsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshItStats = () -> {
            itStatsBar.getChildren().clear();
            int[] sc = com.motorph.payroll.service.DashboardDataService.getItTicketStats(empId);
            itStatsBar.getChildren().addAll(
                d.createItStatChip("My Open",         String.valueOf(sc[0]), "#ef4444"),
                d.createItStatChip("In Progress",     String.valueOf(sc[1]), "#f59e0b"),
                d.createItStatChip("Resolved/Closed", String.valueOf(sc[2]), "#22c55e"));
        };
        refreshItStats.run();

        VBox itFormCard = new VBox(12);
        itFormCard.setPadding(new Insets(20));
        itFormCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#bfdbfe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        Label itFormTitle = new Label("Submit New IT Support Ticket");
        itFormTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        itFormTitle.setTextFill(Color.web("#1e40af"));

        GridPane itGrid = new GridPane();
        itGrid.setHgap(14); itGrid.setVgap(10);

        Label catLbl = new Label("Category:");
        catLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> catBox = new ComboBox<>();
        catBox.getItems().addAll("Payroll System","Password Reset","Software Issue",
            "Hardware Issue","Network","Email","Printer/Scanner","Other");
        catBox.setValue("Other"); catBox.setPrefWidth(200);

        Label priLbl = new Label("Priority:");
        priLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> priBox = new ComboBox<>();
        priBox.getItems().addAll("Critical","High","Medium","Low");
        priBox.setValue("Medium"); priBox.setPrefWidth(120);

        Label subjLbl = new Label("Subject:");
        subjLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField itSubjField = new TextField();
        itSubjField.setPromptText("Brief description of the issue…");
        GridPane.setColumnSpan(itSubjField, 3); GridPane.setHgrow(itSubjField, Priority.ALWAYS);

        Label descLbl = new Label("Description:");
        descLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextArea itDescArea = new TextArea();
        itDescArea.setPromptText("Error messages, steps to reproduce, affected system…");
        itDescArea.setPrefRowCount(3); itDescArea.setWrapText(true);
        GridPane.setColumnSpan(itDescArea, 3); GridPane.setHgrow(itDescArea, Priority.ALWAYS);

        itGrid.add(catLbl,   0, 0); itGrid.add(catBox,      1, 0);
        itGrid.add(priLbl,   2, 0); itGrid.add(priBox,      3, 0);
        itGrid.add(subjLbl,  0, 1); itGrid.add(itSubjField, 1, 1);
        itGrid.add(descLbl,  0, 2); itGrid.add(itDescArea,  1, 2);

        Button itClearBtn = new Button("Clear");
        itClearBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-padding:8 16; -fx-background-radius:6;");
        itClearBtn.setOnAction(e -> { catBox.setValue("Other"); priBox.setValue("Medium"); itSubjField.clear(); itDescArea.clear(); });
        Button itSubmitBtn = new Button("Submit IT Ticket");
        itSubmitBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:9 24; -fx-background-radius:6;");
        HBox itSubmitBar = new HBox(10, itClearBtn, itSubmitBtn);
        itSubmitBar.setAlignment(Pos.CENTER_RIGHT);
        itFormCard.getChildren().addAll(itFormTitle, itGrid, itSubmitBar);

        Label itHistLbl = new Label("My IT Ticket History");
        itHistLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        itHistLbl.setTextFill(Color.web("#0f172a"));
        ComboBox<String> itStatusFilter = new ComboBox<>();
        itStatusFilter.getItems().addAll("All","Open","In Progress","Resolved","Closed");
        itStatusFilter.setValue("All"); itStatusFilter.setPrefWidth(130);
        Button itRefreshBtn = new Button("⟳ Refresh");
        itRefreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        HBox itFilterRow = new HBox(10, new Label("Filter:"), itStatusFilter, itRefreshBtn);
        itFilterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> itTable = new TableView<>();
        itTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        itTable.setStyle("-fx-border-color:#dee2e6; -fx-border-radius:5; -fx-focus-color:transparent;");
        itTable.setPrefHeight(260);

        TableColumn<String[], String> cNo   = new TableColumn<>("Ticket No");
        TableColumn<String[], String> cCat  = new TableColumn<>("Category");
        TableColumn<String[], String> cPri  = new TableColumn<>("Priority");
        TableColumn<String[], String> cSubj = new TableColumn<>("Subject");
        TableColumn<String[], String> cStat = new TableColumn<>("Status");
        TableColumn<String[], String> cDate = new TableColumn<>("Submitted");
        TableColumn<String[], String> cRes  = new TableColumn<>("Resolution");
        cNo.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cCat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cPri.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cSubj.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cStat.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cRes.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
        cPri.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Critical".equals(v)?"#b91c1c":"High".equals(v)?"#ef4444":"Medium".equals(v)?"#f59e0b":"#22c55e";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v)?"#ef4444":"In Progress".equals(v)?"#f59e0b":
                    ("Resolved".equals(v)||"Closed".equals(v))?"#22c55e":"#6b7280";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        itTable.getColumns().addAll(cNo, cCat, cPri, cSubj, cStat, cDate, cRes);

        Runnable loadItHistory = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                .getEmployeeItTicketHistory(empId, itStatusFilter.getValue());
            itTable.getItems().setAll(rows);
            if (rows.isEmpty()) itTable.setPlaceholder(new Label("No tickets yet — submit your first ticket above."));
            refreshItStats.run();
        };
        loadItHistory.run();
        itRefreshBtn.setOnAction(e -> loadItHistory.run());
        itStatusFilter.setOnAction(e -> loadItHistory.run());
        itSubmitBtn.setOnAction(e -> {
            String subject = itSubjField.getText().trim();
            if (subject.isEmpty()) { d.showAlert("Required", "Please enter a subject."); return; }
            String ticketNo = com.motorph.payroll.service.DashboardDataService.submitItTicket(
                empId, empName, "Individual", null, catBox.getValue(),
                priBox.getValue(), subject, itDescArea.getText().trim());
            if (ticketNo != null) {
                itClearBtn.fire(); loadItHistory.run();
                d.showAlert("Ticket Submitted",
                    ticketNo + " submitted.\nOur IT team will review it shortly.");
            } else { d.showAlert("Error", "Could not submit ticket. Please try again."); }
        });

        itTab.getChildren().addAll(itStatsBar, itFormCard, itHistLbl, itFilterRow, itTable);
        Tab tab1 = new Tab("🖥  IT Support", itTab);

        // ═══════════════════════════════════════════════════════════════
        // TAB 2 — HR & Employee Relations
        // ═══════════════════════════════════════════════════════════════
        VBox hrTab = new VBox(14);
        hrTab.setPadding(new Insets(16, 0, 0, 0));

        Label hrInfo = new Label(
            "Use this form to file a Grievance, raise a General Concern, " +
            "or submit a Recognition Nomination for a colleague. " +
            "Your submission will be reviewed by HR in confidence.");
        hrInfo.setWrapText(true);
        hrInfo.setFont(Font.font("Segoe UI", 12));
        hrInfo.setStyle("-fx-text-fill:#0369a1; -fx-background-color:#e0f2fe;" +
            "-fx-padding:10 14; -fx-background-radius:8;");

        HBox hrStatsBar = new HBox(14);
        hrStatsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable[] hrStatsReload = {null};
        hrStatsReload[0] = () -> new Thread(() -> {
            long[] erc = DashboardDataService.getERStatusCounts(empId);
            long open = erc[0], inProg = erc[1], resolved = erc[2];
            final long fo = open, fi = inProg, fr = resolved;
            Platform.runLater(() -> {
                hrStatsBar.getChildren().setAll(
                    d.createItStatChip("My Open",         String.valueOf(fo), "#ef4444"),
                    d.createItStatChip("In Progress",     String.valueOf(fi), "#f59e0b"),
                    d.createItStatChip("Resolved/Closed", String.valueOf(fr), "#22c55e"));
            });
        }, "hr-er-stats").start();
        hrStatsReload[0].run();

        VBox hrFormCard = new VBox(12);
        hrFormCard.setPadding(new Insets(20));
        hrFormCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#bbf7d0; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        Label hrFormTitle = new Label("Submit HR / Employee Relations Case");
        hrFormTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        hrFormTitle.setTextFill(Color.web("#166534"));

        GridPane hrGrid = new GridPane();
        hrGrid.setHgap(14); hrGrid.setVgap(10);

        Label hrTypeLbl = new Label("Case Type:");
        hrTypeLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> hrTypeBox = new ComboBox<>();
        hrTypeBox.getItems().addAll(
            "Grievance",
            "General Concern",
            "Recognition Nomination",
            "Workplace Safety / Incident",
            "Benefits / Payroll Concern");
        hrTypeBox.setValue("Grievance"); hrTypeBox.setPrefWidth(230);

        Label hrSevLbl = new Label("Severity:");
        hrSevLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> hrSevBox = new ComboBox<>();
        hrSevBox.getItems().addAll("Low","Medium","High","Critical");
        hrSevBox.setValue("Medium"); hrSevBox.setPrefWidth(120);
        hrTypeBox.valueProperty().addListener((o, ov, nv) -> {
            boolean hidesSev = "Recognition Nomination".equals(nv) || "General Concern".equals(nv);
            hrSevLbl.setVisible(!hidesSev); hrSevBox.setVisible(!hidesSev);
        });

        Label hrSubjLbl = new Label("Subject:");
        hrSubjLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField hrSubjField = new TextField();
        hrSubjField.setPromptText("Brief title of your concern or nomination…");
        GridPane.setColumnSpan(hrSubjField, 3); GridPane.setHgrow(hrSubjField, Priority.ALWAYS);

        Label hrDescLbl = new Label("Details:");
        hrDescLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextArea hrDescArea = new TextArea();
        hrDescArea.setPromptText("Describe the situation, incident, or nomination in detail…");
        hrDescArea.setPrefRowCount(4); hrDescArea.setWrapText(true);
        GridPane.setColumnSpan(hrDescArea, 3); GridPane.setHgrow(hrDescArea, Priority.ALWAYS);

        hrGrid.add(hrTypeLbl,  0, 0); hrGrid.add(hrTypeBox,   1, 0);
        hrGrid.add(hrSevLbl,   2, 0); hrGrid.add(hrSevBox,    3, 0);
        hrGrid.add(hrSubjLbl,  0, 1); hrGrid.add(hrSubjField, 1, 1);
        hrGrid.add(hrDescLbl,  0, 2); hrGrid.add(hrDescArea,  1, 2);

        Button hrClearBtn = new Button("Clear");
        hrClearBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-padding:8 16; -fx-background-radius:6;");
        hrClearBtn.setOnAction(e -> { hrTypeBox.setValue("Grievance"); hrSevBox.setValue("Medium"); hrSubjField.clear(); hrDescArea.clear(); });
        Button hrSubmitBtn = new Button("Submit to HR");
        hrSubmitBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:9 24; -fx-background-radius:6;");
        HBox hrSubmitBar = new HBox(10, hrClearBtn, hrSubmitBtn);
        hrSubmitBar.setAlignment(Pos.CENTER_RIGHT);
        hrFormCard.getChildren().addAll(hrFormTitle, hrGrid, hrSubmitBar);

        Label hrHistLbl = new Label("My HR Case History");
        hrHistLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        hrHistLbl.setTextFill(Color.web("#0f172a"));
        ComboBox<String> hrStatusFilter = new ComboBox<>();
        hrStatusFilter.getItems().addAll("All","Open","In Progress","Resolved","Closed");
        hrStatusFilter.setValue("All"); hrStatusFilter.setPrefWidth(130);
        Button hrRefreshBtn = new Button("⟳ Refresh");
        hrRefreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        HBox hrFilterRow = new HBox(10, new Label("Filter:"), hrStatusFilter, hrRefreshBtn);
        hrFilterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> hrTable = new TableView<>();
        hrTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        hrTable.setStyle("-fx-border-color:#dee2e6; -fx-border-radius:5; -fx-focus-color:transparent;");
        hrTable.setPrefHeight(260);
        hrTable.setPlaceholder(new Label("No cases filed yet."));

        TableColumn<String[], String> hrCId   = new TableColumn<>("Case #");
        TableColumn<String[], String> hrCType = new TableColumn<>("Type");
        TableColumn<String[], String> hrCSubj = new TableColumn<>("Subject");
        TableColumn<String[], String> hrCSev  = new TableColumn<>("Severity");
        TableColumn<String[], String> hrCStat = new TableColumn<>("Status");
        TableColumn<String[], String> hrCDate = new TableColumn<>("Filed Date");
        TableColumn<String[], String> hrCNote = new TableColumn<>("HR Action / Notes");
        hrCId.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        hrCType.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        hrCSubj.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        hrCSev.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        hrCStat.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        hrCDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        hrCNote.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        hrCStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v)?"#ef4444":"In Progress".equals(v)?"#f59e0b":
                    ("Resolved".equals(v)||"Closed".equals(v))?"#22c55e":"#94a3b8";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
            }
        });
        hrTable.getColumns().addAll(hrCId, hrCType, hrCSubj, hrCSev, hrCStat, hrCDate, hrCNote);

        Runnable[] loadHrHistRef = {null};
        loadHrHistRef[0] = () -> new Thread(() -> {
            DashboardDataService.ensureEmployeeRelationsTable();
            java.util.List<String[]> rows =
                DashboardDataService.getERHistoryRows(empId, hrStatusFilter.getValue());
            final java.util.List<String[]> fr = rows;
            Platform.runLater(() -> {
                hrTable.getItems().setAll(fr);
                if (fr.isEmpty()) hrTable.setPlaceholder(new Label("No cases filed yet."));
                hrStatsReload[0].run();
            });
        }, "hr-hist-loader").start();
        loadHrHistRef[0].run();
        hrRefreshBtn.setOnAction(e -> loadHrHistRef[0].run());
        hrStatusFilter.setOnAction(e -> loadHrHistRef[0].run());

        hrSubmitBtn.setOnAction(e -> {
            String subject = hrSubjField.getText().trim();
            String type    = hrTypeBox.getValue();
            String sev     = hrSevBox.isVisible() ? hrSevBox.getValue() : null;
            String desc    = hrDescArea.getText().trim();
            if (subject.isEmpty()) { d.showAlert("Required", "Please enter a subject."); return; }
            new Thread(() -> {
                DashboardDataService.insertERCase(empId, type, subject, sev,
                    "Open", desc, null, empId);
                Platform.runLater(() -> {
                    hrClearBtn.fire();
                    loadHrHistRef[0].run();
                    d.showAlert("Case Submitted",
                        "Your " + type + " has been submitted to HR.\n\n" +
                        "HR will review your case in confidence and respond as soon as possible.\n" +
                        "Track the status in your case history below.");
                });
            }, "hr-er-submit").start();
        });

        hrTab.getChildren().addAll(hrInfo, hrStatsBar, hrFormCard, hrHistLbl, hrFilterRow, hrTable);
        Tab tab2 = new Tab("📋  HR & Employee Relations", hrTab);

        tabs.getTabs().addAll(tab1, tab2);

        // Auto-refresh IT history every 10 seconds
        javafx.animation.Timeline empHelpTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10),
                ev -> { loadItHistory.run(); loadHrHistRef[0].run(); }));
        empHelpTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        empHelpTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) empHelpTimer.stop(); });

        layout.getChildren().addAll(header, tabs);
        return layout;
    }

    void showHelpDialog() {
        Stage helpStage = new Stage();
        helpStage.initModality(Modality.APPLICATION_MODAL);
        helpStage.setTitle("Help & Support - MotorPH");
        helpStage.setResizable(false);
        helpStage.setWidth(500);
        helpStage.setHeight(400);

        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8fafc;");
        layout.setAlignment(Pos.TOP_CENTER);

        Label titleLabel = new Label("Help & Support");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.web("#2c3e50"));

        VBox helpContent = new VBox(15);
        helpContent.setStyle("-fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 20;");

        Label supportLabel = new Label("For assistance, please contact:");
        supportLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        supportLabel.setTextFill(Color.web("#2c3e50"));

        Label hrLabel = new Label("HR Department:");
        hrLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        hrLabel.setTextFill(Color.web("#495057"));
        Label hrEmail = new Label("Email: hr@motorph.com");
        Label hrPhone = new Label("Phone: (02) 8123-4567");

        Label itLabel = new Label("IT Support:");
        itLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        itLabel.setTextFill(Color.web("#495057"));
        Label itEmail = new Label("Email: support@motorph.com");
        Label itPhone = new Label("Phone: (02) 8765-4321");

        Label hoursLabel = new Label("Business Hours:");
        hoursLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        hoursLabel.setTextFill(Color.web("#495057"));
        Label hoursText = new Label("Monday - Friday: 8:00 AM - 6:00 PM\nSaturday: 9:00 AM - 3:00 PM");

        Label resourcesLabel = new Label("Online Resources:");
        resourcesLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        resourcesLabel.setTextFill(Color.web("#495057"));
        Label resourcesText = new Label("• Employee Handbook\n• Training Materials\n• Policy Documents");

        helpContent.getChildren().addAll(
            supportLabel,
            hrLabel, hrEmail, hrPhone,
            new Label(""),
            itLabel, itEmail, itPhone,
            new Label(""),
            hoursLabel, hoursText,
            new Label(""),
            resourcesLabel, resourcesText
        );

        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 6; -fx-background-radius: 6;");
        closeBtn.setOnAction(e -> helpStage.close());

        layout.getChildren().addAll(titleLabel, helpContent, closeBtn);

        Scene scene = new Scene(layout);
        helpStage.setScene(scene);
        helpStage.centerOnScreen();
        helpStage.show();
    }
}
