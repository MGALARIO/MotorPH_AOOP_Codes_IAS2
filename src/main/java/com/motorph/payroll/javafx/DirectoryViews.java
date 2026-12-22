package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.util.List;
import java.util.ArrayList;
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class DirectoryViews {

    private final BaseDashboard d;

    DirectoryViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createUnifiedEmployeeDirectoryView(String userRole) {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        String titleColor = userRole.equals("admin") ? "#008080" : "#3b82f6";
        HBox header = d.createStandardHeader("← Back", "Employee Directory", titleColor);
        Button backBtn = (Button) header.getChildren().get(0);
        
        // Polymorphic back: returns to whichever role's dashboard launched this view
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        HBox toolBar = new HBox(10);
        toolBar.setAlignment(Pos.CENTER_LEFT);
        toolBar.setPadding(new Insets(14, 20, 14, 20));
        toolBar.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#dbeafe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by name, ID, position, department, or status…");
        searchField.setPrefWidth(380);
        searchField.setStyle("-fx-border-color:#e2e8f0; -fx-border-radius:6; -fx-padding:9;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b;" +
            "-fx-padding:9 20; -fx-background-radius:6;");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("👁  View Details");
        viewBtn.setStyle("-fx-background-color:#2563eb; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        viewBtn.setDisable(true);

        if (userRole.equals("management")) {
            Label readOnlyBadge = new Label("View Only");
            readOnlyBadge.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
            readOnlyBadge.setTextFill(Color.web("#64748b"));
            readOnlyBadge.setStyle("-fx-background-color:#f1f5f9; -fx-padding:5 10; -fx-background-radius:20;" +
                "-fx-border-color:#cbd5e1; -fx-border-width:1; -fx-border-radius:20;");
            toolBar.getChildren().addAll(searchField, searchBtn, clearBtn, spacer, viewBtn, readOnlyBadge);
        } else {
            toolBar.getChildren().addAll(searchField, searchBtn, clearBtn, spacer, viewBtn);
        }

        // Employee table - columns vary by role
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(500);
        table.setPlaceholder(new Label("Loading employees…"));

        if (userRole.equals("admin")) {
            TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
            TableColumn<String[], String> cName = new TableColumn<>("Full Name");
            TableColumn<String[], String> cPos  = new TableColumn<>("Position");
            TableColumn<String[], String> cDept = new TableColumn<>("Department");
            TableColumn<String[], String> cStat = new TableColumn<>("Status");
            TableColumn<String[], String> cHire = new TableColumn<>("Date Hired");
            TableColumn<String[], String> cPhone = new TableColumn<>("Phone");
            TableColumn<String[], String> cSal  = new TableColumn<>("Salary");

            cId.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
            cName.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
            cPos.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
            cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
            cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
            cHire.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
            cPhone.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
            cSal.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));

            cStat.setCellFactory(col -> new TableCell<String[], String>() {
                @Override protected void updateItem(String v, boolean empty) {
                    super.updateItem(v, empty);
                    if (empty || v == null) { setText(null); setStyle(""); return; }
                    String c = v.toLowerCase().contains("active") ? "#16a34a"
                        : v.toLowerCase().contains("inactive") || v.toLowerCase().contains("terminated") ? "#dc2626" : "#f59e0b";
                    setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
                }
            });
            table.getColumns().addAll(cId, cName, cPos, cDept, cStat, cHire, cPhone, cSal);
        } else {
            TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
            TableColumn<String[], String> cName = new TableColumn<>("Full Name");
            TableColumn<String[], String> cPos  = new TableColumn<>("Position");
            TableColumn<String[], String> cDept = new TableColumn<>("Department");
            TableColumn<String[], String> cStat = new TableColumn<>("Status");
            TableColumn<String[], String> cHire = new TableColumn<>("Date Hired");
            TableColumn<String[], String> cPhone = new TableColumn<>("Phone");

            cId.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
            cName.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
            cPos.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
            cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
            cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
            cHire.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
            cPhone.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));

            cStat.setCellFactory(col -> new TableCell<String[], String>() {
                @Override protected void updateItem(String v, boolean empty) {
                    super.updateItem(v, empty);
                    if (empty || v == null) { setText(null); setStyle(""); return; }
                    String c = v.toLowerCase().contains("active") ? "#16a34a"
                        : v.toLowerCase().contains("inactive") || v.toLowerCase().contains("terminated") ? "#dc2626" : "#f59e0b";
                    setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
                }
            });
            table.getColumns().addAll(cId, cName, cPos, cDept, cStat, cHire, cPhone);
        }

        loadEmployeeDirectoryData(table, viewBtn, searchField, searchBtn, clearBtn, userRole);

        layout.getChildren().addAll(header, toolBar, table);
        return layout;
    }

    void loadEmployeeDirectoryData(TableView<String[]> table, Button viewBtn, 
                                        TextField searchField, Button searchBtn, Button clearBtn, String userRole) {
        java.util.List<String[]> allEmployees;
        if (userRole.equals("admin")) {
            allEmployees = com.motorph.payroll.service.DashboardDataService.getEmployeeDirectoryAdmin();
        } else {
            allEmployees = com.motorph.payroll.service.DashboardDataService.getEmployeeDirectoryReadOnly();
        }
        if (allEmployees.isEmpty()) table.setPlaceholder(new Label("No employees found."));
        table.getItems().setAll(allEmployees);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) ->
            viewBtn.setDisable(sel == null));

        // Double-click: view profile with role-specific access (admin sees salary, management does not)
        table.setOnMouseClicked(evt -> {
            if (evt.getClickCount() == 2) {
                String[] sel = table.getSelectionModel().getSelectedItem();
                if (sel != null) d.openEmployeeProfileDialog(sel[0], !userRole.equals("admin"));
            }
        });

        viewBtn.setOnAction(e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) d.openEmployeeProfileDialog(sel[0], !userRole.equals("admin"));
        });

        searchField.setOnAction(e -> searchBtn.fire());
        searchBtn.setOnAction(e -> {
            String term = searchField.getText().toLowerCase().trim();
            table.getItems().clear();
            if (term.isEmpty()) { table.getItems().setAll(allEmployees); return; }
            for (String[] emp : allEmployees) {
                if (emp[0].contains(term) || emp[1].toLowerCase().contains(term)
                    || emp[2].toLowerCase().contains(term) || emp[3].toLowerCase().contains(term)
                    || emp[4].toLowerCase().contains(term))
                    table.getItems().add(emp);
            }
        });
        clearBtn.setOnAction(e -> { searchField.clear(); table.getItems().setAll(allEmployees); });
    }

    VBox createManagementEmployeeDirectoryView() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("← Back", "Employee Directory", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        HBox toolBar = new HBox(10);
        toolBar.setAlignment(Pos.CENTER_LEFT);
        toolBar.setPadding(new Insets(14, 20, 14, 20));
        toolBar.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#dbeafe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by name, ID, position, department, or status…");
        searchField.setPrefWidth(380);
        searchField.setStyle("-fx-border-color:#e2e8f0; -fx-border-radius:6; -fx-padding:9;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b;" +
            "-fx-padding:9 20; -fx-background-radius:6;");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("👁  View Details");
        viewBtn.setStyle("-fx-background-color:#2563eb; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        viewBtn.setDisable(true);

        Label readOnlyBadge = new Label("View Only");
        readOnlyBadge.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
        readOnlyBadge.setTextFill(Color.web("#64748b"));
        readOnlyBadge.setStyle("-fx-background-color:#f1f5f9; -fx-padding:5 10; -fx-background-radius:20;" +
            "-fx-border-color:#cbd5e1; -fx-border-width:1; -fx-border-radius:20;");

        toolBar.getChildren().addAll(searchField, searchBtn, clearBtn, spacer, viewBtn, readOnlyBadge);

        // Employee table (no salary column)
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(500);
        table.setPlaceholder(new Label("Loading employees…"));

        TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
        TableColumn<String[], String> cName = new TableColumn<>("Full Name");
        TableColumn<String[], String> cPos  = new TableColumn<>("Position");
        TableColumn<String[], String> cDept = new TableColumn<>("Department");
        TableColumn<String[], String> cStat = new TableColumn<>("Status");
        TableColumn<String[], String> cHire = new TableColumn<>("Date Hired");
        TableColumn<String[], String> cPhone = new TableColumn<>("Phone");

        cId.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cName.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cPos.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cHire.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cPhone.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));

        cStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = v.toLowerCase().contains("active") ? "#16a34a"
                    : v.toLowerCase().contains("inactive") || v.toLowerCase().contains("terminated") ? "#dc2626" : "#f59e0b";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
            }
        });
        table.getColumns().addAll(cId, cName, cPos, cDept, cStat, cHire, cPhone);

        // Load employees via service layer (read-only, no salary)
        java.util.List<String[]> allEmployees =
            com.motorph.payroll.service.DashboardDataService.getEmployeeDirectoryReadOnly();
        if (allEmployees.isEmpty()) table.setPlaceholder(new Label("No employees found."));
        table.getItems().setAll(allEmployees);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) ->
            viewBtn.setDisable(sel == null));

        // Double-click: opens profile without salary (confidential for management)
        table.setOnMouseClicked(evt -> {
            if (evt.getClickCount() == 2) {
                String[] sel = table.getSelectionModel().getSelectedItem();
                if (sel != null) d.openEmployeeProfileDialog(sel[0], false);
            }
        });

        viewBtn.setOnAction(e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) d.openEmployeeProfileDialog(sel[0], false);
        });

        searchField.setOnAction(e -> searchBtn.fire());
        searchBtn.setOnAction(e -> {
            String term = searchField.getText().toLowerCase().trim();
            table.getItems().clear();
            if (term.isEmpty()) { table.getItems().setAll(allEmployees); return; }
            for (String[] emp : allEmployees) {
                if (emp[0].contains(term) || emp[1].toLowerCase().contains(term)
                    || emp[2].toLowerCase().contains(term) || emp[3].toLowerCase().contains(term)
                    || emp[4].toLowerCase().contains(term))
                    table.getItems().add(emp);
            }
        });
        clearBtn.setOnAction(e -> { searchField.clear(); table.getItems().setAll(allEmployees); });

        Label countLbl = new Label(allEmployees.size() + " employees");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        layout.getChildren().addAll(header, toolBar, countLbl, table);
        return layout;
    }

    VBox createManagementDepartmentReportsView() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("← Back", "Department Reports", "#8b5cf6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        VBox controlsCard = new VBox(12);
        controlsCard.setPadding(new Insets(16, 20, 16, 20));
        controlsCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#ede9fe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        Label ctrlTitle = new Label("Report Configuration");
        ctrlTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        ctrlTitle.setTextFill(Color.web("#6d28d9"));

        HBox controlsRow = new HBox(16);
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        Label typeLbl = new Label("Report Type:");
        typeLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll(
            "Headcount Report",
            "Attendance Summary",
            "Leave Summary",
            "Productivity Overview");
        typeBox.setValue("Headcount Report"); typeBox.setPrefWidth(200);

        Label periodLbl = new Label("Period:");
        periodLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> periodBox = new ComboBox<>();
        periodBox.getItems().addAll(
            "This Month", "Last Month",
            "This Quarter", "Last Quarter",
            "This Year", "All Time", "Custom Range");
        periodBox.setValue("This Month"); periodBox.setPrefWidth(140);

        // Custom date range pickers (hidden by default)
        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPrefWidth(130);
        startDatePicker.setVisible(false);
        startDatePicker.setManaged(false);
        DatePicker endDatePicker = new DatePicker();
        endDatePicker.setPrefWidth(130);
        endDatePicker.setVisible(false);
        endDatePicker.setManaged(false);

        // Show/hide date pickers based on period selection
        periodBox.setOnAction(e -> {
            boolean isCustom = "Custom Range".equals(periodBox.getValue());
            startDatePicker.setVisible(isCustom);
            startDatePicker.setManaged(isCustom);
            endDatePicker.setVisible(isCustom);
            endDatePicker.setManaged(isCustom);
        });

        Button generateBtn = new Button("▶  Generate Report");
        generateBtn.setStyle("-fx-background-color:#8b5cf6; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");

        controlsRow.getChildren().addAll(typeLbl, typeBox, periodLbl, periodBox, startDatePicker, endDatePicker, generateBtn);
        controlsCard.getChildren().addAll(ctrlTitle, controlsRow);

        Label statusLbl = new Label("Select a report type and period, then click Generate.");
        statusLbl.setFont(Font.font("Segoe UI", 12));
        statusLbl.setTextFill(Color.web("#64748b"));

        // Results table: columns are rebuilt on each Generate
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(380);
        table.setPlaceholder(new Label("Click Generate to load report data."));

        // Holds last generated data
        java.util.List<String[]> lastData = new java.util.ArrayList<>();
        String[] lastHeaders = new String[0];

        // Wrap data references in array to allow lambda capture
        final java.util.List<String[]>[] dataRef    = new java.util.List[]{lastData};
        final String[][]                 headersRef = new String[][]{lastHeaders};

        generateBtn.setOnAction(e -> {
            String reportType = typeBox.getValue();
            String periodType = periodBox.getValue();
            
            // Validate custom date range
            if ("Custom Range".equals(periodType)) {
                if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
                    d.showAlert("Validation", "Please select both start and end dates for custom range.");
                    return;
                }
                if (startDatePicker.getValue().isAfter(endDatePicker.getValue())) {
                    d.showAlert("Validation", "Start date must be before or equal to end date.");
                    return;
                }
            }
            
            table.getColumns().clear();
            table.getItems().clear();
            dataRef[0].clear();
            statusLbl.setText("Loading…");

            try {
                Object[] result;
                if ("Custom Range".equals(periodType)) {
                    result = com.motorph.payroll.service.DashboardDataService
                        .generateDepartmentReport(reportType, periodType, startDatePicker.getValue(), endDatePicker.getValue());
                } else {
                    result = com.motorph.payroll.service.DashboardDataService
                        .generateDepartmentReport(reportType, periodType);
                }
                String[] headers = (String[]) result[0];
                @SuppressWarnings("unchecked")
                java.util.List<String[]> rows = (java.util.List<String[]>) result[1];

                for (int i = 0; i < headers.length; i++) {
                    final int ci = i;
                    TableColumn<String[], String> col = new TableColumn<>(headers[ci]);
                    col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                        d.getValue().length > ci ? d.getValue()[ci] : ""));
                    table.getColumns().add(col);
                }
                headersRef[0] = headers;
                dataRef[0] = rows;

                table.getItems().setAll(rows);
                int rowCount = rows.size();
                statusLbl.setText("Generated " + rowCount + " row" + (rowCount != 1 ? "s" : "") +
                    "  •  " + reportType + "  •  " + periodBox.getValue());
                if (rowCount == 0) table.setPlaceholder(new Label("No data found for the selected period."));
            } catch (Exception ex) {
                statusLbl.setText("Error: " + ex.getMessage());
                table.setPlaceholder(new Label("Failed to load report: " + ex.getMessage()));
            }
        });

        layout.getChildren().addAll(header, controlsCard, statusLbl, table);
        return layout;
    }
}
