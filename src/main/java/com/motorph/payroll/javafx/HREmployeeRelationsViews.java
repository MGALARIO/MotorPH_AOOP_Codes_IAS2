package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.util.List;
import java.time.LocalDate;
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;

/**
 * Role/feature views extracted from {@link BaseDashboard}.
 Same package gives access to the host's protected shell helpers via {@link #d}.
 */
class HREmployeeRelationsViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HREmployeeRelationsViews.class);

    private final BaseDashboard d;

    HREmployeeRelationsViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createHREmployeeRelationsView() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Employee Relations", "#3b82f6");
        // back button wired by d.navigateTo() caller

        // ── Stat cards ────────────────────────────────────────────────────────
        Label openLbl      = new Label("—");
        Label discLbl      = new Label("—");
        Label recogLbl     = new Label("—");
        Label payDispLbl   = new Label("—");
        Label resolvedLbl  = new Label("—");
        for (Label l : new Label[]{openLbl, discLbl, recogLbl, payDispLbl, resolvedLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        HBox statsRow = new HBox(20,
            d.buildMaintStatCard("Open Grievances",      openLbl,     "#ef4444"),
            d.buildMaintStatCard("Disciplinary Actions", discLbl,     "#f59e0b"),
            d.buildMaintStatCard("Recognitions",         recogLbl,    "#22c55e"),
            d.buildMaintStatCard("Pay Disputes",         payDispLbl,  "#8b5cf6"),
            d.buildMaintStatCard("Resolved This Month",  resolvedLbl, "#3b82f6"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── Filter bar ────────────────────────────────────────────────────────
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("All Types","Grievance","Disciplinary","Recognition","General Concern","Pay Dispute");
        typeBox.setValue("All Types"); typeBox.setPrefWidth(170);

        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("All Statuses","Open","In Progress","Resolved","Closed");
        statusBox.setValue("All Statuses"); statusBox.setPrefWidth(150);

        TextField searchFld = new TextField();
        searchFld.setPromptText("Search by employee name or ID…"); searchFld.setPrefWidth(240);

        Button logBtn = new Button("+ Log New Case");
        logBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");

        Region fs = new Region(); HBox.setHgrow(fs, Priority.ALWAYS);
        HBox filterBar = new HBox(10, searchFld, typeBox, statusBox, fs, logBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        // ── Table ─────────────────────────────────────────────────────────────
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(420);
        table.setStyle("-fx-background-color:white; -fx-background-radius:10;");
        table.setPlaceholder(new Label("No cases found."));

        TableColumn<String[], String> cId      = new TableColumn<>("Case #");
        TableColumn<String[], String> cEmp     = new TableColumn<>("Employee");
        TableColumn<String[], String> cType    = new TableColumn<>("Type");
        TableColumn<String[], String> cSubj    = new TableColumn<>("Subject");
        TableColumn<String[], String> cSev     = new TableColumn<>("Severity");
        TableColumn<String[], String> cStatus  = new TableColumn<>("Status");
        TableColumn<String[], String> cDate    = new TableColumn<>("Logged Date");

        cId.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 ? d.getValue()[0] : ""));
        cEmp.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 ? d.getValue()[1] : ""));
        cType.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 ? d.getValue()[2] : ""));
        cSubj.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 3 ? d.getValue()[3] : ""));
        cSev.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 4 ? d.getValue()[4] : ""));
        cStatus.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 5 ? d.getValue()[5] : ""));
        cDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 6 ? d.getValue()[6] : ""));

        cType.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Grievance".equals(v) ? "#ef4444" : "Disciplinary".equals(v) ? "#f59e0b"
                    : "Recognition".equals(v) ? "#22c55e" : "#3b82f6";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold;");
            }
        });
        cStatus.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v) ? "#ef4444" : "In Progress".equals(v) ? "#f59e0b"
                    : ("Resolved".equals(v) || "Closed".equals(v)) ? "#22c55e" : "#94a3b8";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold;");
            }
        });
        table.getColumns().addAll(cId, cEmp, cType, cSubj, cSev, cStatus, cDate);

        javafx.collections.ObservableList<String[]> master =
            javafx.collections.FXCollections.observableArrayList();
        javafx.collections.transformation.FilteredList<String[]> filtered =
            new javafx.collections.transformation.FilteredList<>(master, p -> true);
        javafx.collections.transformation.SortedList<String[]> sorted =
            new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        Label countLbl = new Label("");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        Runnable applyFilter = () -> {
            String q    = searchFld.getText() == null ? "" : searchFld.getText().toLowerCase().trim();
            String type = typeBox.getValue();
            String stat = statusBox.getValue();
            filtered.setPredicate(r -> {
                boolean mq = q.isEmpty()
                    || (r.length > 1 && r[1] != null && r[1].toLowerCase().contains(q))
                    || (r.length > 0 && r[0] != null && r[0].toLowerCase().contains(q));
                boolean mt = "All Types".equals(type)    || (r.length > 2 && type.equals(r[2]));
                boolean ms = "All Statuses".equals(stat) || (r.length > 5 && stat.equals(r[5]));
                return mq && mt && ms;
            });
            countLbl.setText("Showing " + filtered.size() + " of " + master.size() + " cases");
        };
        searchFld.textProperty().addListener((o, ov, nv) -> applyFilter.run());
        typeBox.valueProperty().addListener((o, ov, nv) -> applyFilter.run());
        statusBox.valueProperty().addListener((o, ov, nv) -> applyFilter.run());

        // ── Data loader ───────────────────────────────────────────────────────
        Runnable[] reloadRef = {null};
        reloadRef[0] = () -> new Thread(() -> {
            DashboardDataService.ensureEmployeeRelationsTable();
            java.util.List<String[]> rows = DashboardDataService.getEmployeeRelationsRows();
            final java.util.List<String[]> fr = rows;
            Platform.runLater(() -> {
                master.setAll(fr);
                applyFilter.run();
                long open  = fr.stream().filter(r -> r.length > 5 && "Open".equals(r[5])).count();
                long disc  = fr.stream().filter(r -> r.length > 2 && "Disciplinary".equals(r[2])).count();
                long recog = fr.stream().filter(r -> r.length > 2 && "Recognition".equals(r[2])).count();
                long payDisp = fr.stream().filter(r -> r.length > 2 && "Pay Dispute".equals(r[2])).count();
                java.time.LocalDate now = java.time.LocalDate.now();
                String thisMonth = now.getYear() + "-" +
                    String.format("%02d", now.getMonthValue());
                long res = fr.stream().filter(r -> r.length > 6 && r[6] != null
                    && r[6].startsWith(thisMonth)
                    && ("Resolved".equals(r[5]) || "Closed".equals(r[5]))).count();
                openLbl.setText(String.valueOf(open));
                discLbl.setText(String.valueOf(disc));
                recogLbl.setText(String.valueOf(recog));
                payDispLbl.setText(String.valueOf(payDisp));
                resolvedLbl.setText(String.valueOf(res));
            });
        }, "er-loader").start();
        reloadRef[0].run();

        // ── View/Update on row double-click ───────────────────────────────────
        table.setOnMouseClicked(ev -> {
            if (ev.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null) {
                String[] row = table.getSelectionModel().getSelectedItem();
                if (row.length > 2 && "Pay Dispute".equals(row[2])) {
                    showPayDisputeDialog(row, reloadRef[0]);
                } else {
                    showERCaseDialog(row, false, reloadRef[0]);
                }
            }
        });

        // ── Log New Case ──────────────────────────────────────────────────────
        logBtn.setOnAction(e -> showERCaseDialog(null, true, reloadRef[0]));

        layout.getChildren().addAll(header, statsRow, filterBar, table, countLbl);
        return layout;
    }

    void showERCaseDialog(String[] row, boolean isNew, Runnable reload) {
        boolean editable = isNew || !"Closed".equals(row[5]);
        Stage dlg = new Stage();
        dlg.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dlg.setTitle(isNew ? "Log New ER Case" : "ER Case #" + row[0]);
        dlg.setWidth(520); dlg.setHeight(560);

        VBox root = new VBox(10);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label(isNew ? "Log New Employee Relations Case"
            : "Case #" + row[0] + " — " + (row.length > 1 ? row[1] : ""));
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#1e293b"));

        // Employee ID
        TextField empIdFld = new TextField(isNew ? "" : (row.length > 9 ? row[9] : ""));
        empIdFld.setPromptText("Employee ID (e.g. EMP001)");
        empIdFld.setEditable(isNew);

        ComboBox<String> typeFld = new ComboBox<>();
        typeFld.getItems().addAll("Grievance","Disciplinary","Recognition","General Concern","Pay Dispute");
        typeFld.setValue(isNew ? "Grievance" : (row.length > 2 ? row[2] : "Grievance"));

        TextField subjFld = new TextField(isNew ? "" : (row.length > 3 ? row[3] : ""));
        subjFld.setPromptText("Subject / Title");

        ComboBox<String> sevFld = new ComboBox<>();
        sevFld.getItems().addAll("—","Low","Medium","High","Critical");
        String sevVal = isNew ? "Medium" : (row.length > 4 ? row[4] : "—");
        sevFld.setValue(sevVal != null ? sevVal : "—");

        ComboBox<String> statusFld = new ComboBox<>();
        statusFld.getItems().addAll("Open","In Progress","Resolved","Closed");
        statusFld.setValue(isNew ? "Open" : (row.length > 5 ? row[5] : "Open"));

        TextArea descFld = new TextArea(isNew ? "" : (row.length > 7 ? row[7] : ""));
        descFld.setPromptText("Description / Details of the case…");
        descFld.setPrefRowCount(3); descFld.setWrapText(true);

        TextArea actionFld = new TextArea(isNew ? "" : (row.length > 8 ? row[8] : ""));
        actionFld.setPromptText("Action taken / Resolution notes…");
        actionFld.setPrefRowCount(3); actionFld.setWrapText(true);

        for (javafx.scene.control.Control ctrl : new javafx.scene.control.Control[]{
                empIdFld, typeFld, subjFld, sevFld, statusFld, descFld, actionFld})
            ctrl.setMaxWidth(Double.MAX_VALUE);

        if (!editable) {
            for (javafx.scene.control.Control ctrl : new javafx.scene.control.Control[]{
                    typeFld, subjFld, sevFld, statusFld, descFld, actionFld})
                ctrl.setDisable(true);
        }

        Button saveBtn = new Button(isNew ? "Log Case" : "Save Changes");
        saveBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        cancelBtn.setOnAction(e -> dlg.close());

        if (!editable) saveBtn.setDisable(true);

        saveBtn.setOnAction(e -> {
            String empId   = empIdFld.getText().trim();
            String type    = typeFld.getValue();
            String subj    = subjFld.getText().trim();
            String sev     = sevFld.getValue();
            String status  = statusFld.getValue();
            String desc    = descFld.getText().trim();
            String action  = actionFld.getText().trim();
            if (empId.isEmpty() || subj.isEmpty()) {
                d.showAlert("Required Fields", "Employee ID and Subject are required.");
                return;
            }
            new Thread(() -> {
                if (isNew) {
                    DashboardDataService.insertERCase(empId, type, subj, sev,
                        status, desc, action, d.currentUser.getEmployeeId());
                } else {
                    DashboardDataService.updateERCase(row[0], type, subj, sev,
                        status, desc, action);
                }
                Platform.runLater(() -> { dlg.close(); reload.run(); });
            }, "er-save").start();
        });

        HBox btnRow = new HBox(10, saveBtn, cancelBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title,
            new Label("Employee ID:"), empIdFld,
            new Label("Case Type:"), typeFld,
            new Label("Subject:"), subjFld,
            new Label("Severity:"), sevFld,
            new Label("Status:"), statusFld,
            new Label("Description:"), descFld,
            new Label("Action Taken / Resolution:"), actionFld,
            btnRow);

        ScrollPane sp = new ScrollPane(root);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f8fafc;");
        dlg.setScene(new javafx.scene.Scene(sp, 520, 560));
        dlg.showAndWait();
    }

    void showPayDisputeDialog(String[] row, Runnable reload) {
        Stage dlg = new Stage();
        dlg.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dlg.setTitle("Pay Dispute #" + row[0]);
        dlg.setWidth(550); dlg.setHeight(480);

        VBox root = new VBox(10);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label("Pay Dispute #" + row[0] + " — " + (row.length > 1 ? row[1] : ""));
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#1e293b"));

        // Case ID (read-only)
        TextField caseIdFld = new TextField(row[0]);
        caseIdFld.setEditable(false);
        caseIdFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Employee Name (read-only)
        TextField empNameFld = new TextField(row.length > 1 ? row[1] : "");
        empNameFld.setEditable(false);
        empNameFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Payslip Reference (read-only)
        TextField payslipFld = new TextField(row.length > 3 ? row[3] : "");
        payslipFld.setEditable(false);
        payslipFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Status (editable)
        ComboBox<String> statusFld = new ComboBox<>();
        statusFld.getItems().addAll("Pending","Under Review","Resolved","Rejected");
        statusFld.setValue(row.length > 5 ? row[5] : "Pending");

        // Reason (read-only)
        TextArea reasonFld = new TextArea(row.length > 7 ? row[7] : "");
        reasonFld.setEditable(false);
        reasonFld.setPromptText("Reason for dispute...");
        reasonFld.setPrefRowCount(3); reasonFld.setWrapText(true);
        reasonFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Attachments (read-only)
        TextField attachFld = new TextField(row.length > 8 ? row[8] : "None");
        attachFld.setEditable(false);
        attachFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // HR Action/Resolution (editable)
        TextArea actionFld = new TextArea("");
        actionFld.setPromptText("HR action taken / resolution notes...");
        actionFld.setPrefRowCount(3); actionFld.setWrapText(true);

        for (javafx.scene.control.Control ctrl : new javafx.scene.control.Control[]{
                caseIdFld, empNameFld, payslipFld, statusFld, reasonFld, attachFld, actionFld})
            ctrl.setMaxWidth(Double.MAX_VALUE);

        Button saveBtn = new Button("Save Status Update");
        saveBtn.setStyle("-fx-background-color:#8b5cf6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        cancelBtn.setOnAction(e -> dlg.close());

        saveBtn.setOnAction(e -> {
            String status = statusFld.getValue();
            String action = actionFld.getText().trim();
            new Thread(() -> {
                // Extract dispute_id from "PD-" format
                int disputeId = Integer.parseInt(row[0].replace("PD-", ""));
                DashboardDataService.updatePayDisputeStatus(disputeId, status, action);
                Platform.runLater(() -> { dlg.close(); reload.run(); });
            }, "pay-dispute-save").start();
        });

        HBox btnRow = new HBox(10, saveBtn, cancelBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title,
            new Label("Case ID:"), caseIdFld,
            new Label("Employee:"), empNameFld,
            new Label("Payslip:"), payslipFld,
            new Label("Status:"), statusFld,
            new Label("Reason:"), reasonFld,
            new Label("Attachments:"), attachFld,
            new Label("HR Action / Resolution:"), actionFld,
            btnRow);

        ScrollPane sp = new ScrollPane(root);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f8fafc;");
        dlg.setScene(new javafx.scene.Scene(sp, 550, 480));
        dlg.showAndWait();
    }
}
