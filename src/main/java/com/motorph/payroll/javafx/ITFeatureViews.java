package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.PasswordField;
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
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;

/**
 * IT-role feature views extracted from {@link BaseDashboard}.
 * Same package gives access to the host's protected shell helpers via {@link #d}.
 */
class ITFeatureViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ITFeatureViews.class);

    private final BaseDashboard d;

    ITFeatureViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createITHelpDeskView(String initialStatus) {
        VBox layout = new VBox(16);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color: #f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "IT Help Desk — Ticket Management", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        // --- Stats chips (refreshed on each data load) ---
        HBox statsBar = new HBox(12);
        statsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshItStats = () -> {
            int[] tc = d.getItTicketCounts();
            statsBar.getChildren().setAll(
                createItStatChip("Open",           String.valueOf(tc[0]), "#ef4444"),
                createItStatChip("In Progress",    String.valueOf(tc[1]), "#f59e0b"),
                createItStatChip("Resolved Today", String.valueOf(tc[2]), "#22c55e"));
        };
        refreshItStats.run();

        // --- Filter row ---
        HBox filterRow = new HBox(12);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(14));
        filterRow.setStyle("-fx-background-color: white; -fx-background-radius: 8;" +
            "-fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 8;");

        Label filterLbl = new Label("Filter:");
        filterLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All", "Open", "In Progress", "Resolved", "Closed");
        statusFilter.setValue(initialStatus != null ? initialStatus : "All");
        statusFilter.setPrefWidth(130);

        ComboBox<String> priorityFilter = new ComboBox<>();
        priorityFilter.getItems().addAll("All", "Critical", "High", "Medium", "Low");
        priorityFilter.setValue("All");
        priorityFilter.setPrefWidth(110);

        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.getItems().addAll("All", "Payroll System", "Password Reset",
            "Software Issue", "Hardware Issue", "Network", "Email", "Printer/Scanner", "Other");
        categoryFilter.setValue("All");
        categoryFilter.setPrefWidth(155);

        TextField searchField = new TextField();
        searchField.setPromptText("Search name or subject…");
        searchField.setPrefWidth(210);

        Button filterBtn = new Button("Apply");
        filterBtn.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; " +
            "-fx-font-weight: bold; -fx-padding: 7 16; -fx-background-radius: 6;");

        filterRow.getChildren().addAll(filterLbl, statusFilter, priorityFilter, categoryFilter, searchField, filterBtn);

        // --- Table ---
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<String[], String> colNo       = new TableColumn<>("Ticket No");
        TableColumn<String[], String> colName     = new TableColumn<>("Requester");
        TableColumn<String[], String> colCat      = new TableColumn<>("Category");
        TableColumn<String[], String> colPri      = new TableColumn<>("Priority");
        TableColumn<String[], String> colSubject  = new TableColumn<>("Subject");
        TableColumn<String[], String> colStatus   = new TableColumn<>("Status");
        TableColumn<String[], String> colCreated  = new TableColumn<>("Created");
        TableColumn<String[], String> colAction   = new TableColumn<>("Action");

        colNo.setCellValueFactory(d      -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        colName.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        colCat.setCellValueFactory(d     -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        colPri.setCellValueFactory(d     -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        colSubject.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        colStatus.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
        colCreated.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));

        colNo.setPrefWidth(110); colName.setPrefWidth(130); colCat.setPrefWidth(140);
        colPri.setPrefWidth(85); colSubject.setPrefWidth(230); colStatus.setPrefWidth(95);
        colCreated.setPrefWidth(120); colAction.setPrefWidth(80);

        colPri.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Critical".equals(v) ? "#b91c1c" : "High".equals(v) ? "#ef4444" : "Medium".equals(v) ? "#f59e0b" : "#22c55e";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        colStatus.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v) ? "#ef4444" : "In Progress".equals(v) ? "#f59e0b" : "Resolved".equals(v) ? "#22c55e" : "#6b7280";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        // Holder so colAction cell factory can reference loadData defined below
        Runnable[] refreshHolder = {null};

        colAction.setCellFactory(col -> new TableCell<String[], String>() {
            final Button btn = new Button("Update");
            { btn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;"); }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                setGraphic(btn);
                btn.setOnAction(e -> openTicketUpdateDialog(getTableView().getItems().get(getIndex()), getTableView(), () -> { if (refreshHolder[0] != null) refreshHolder[0].run(); }));
            }
        });

        table.getColumns().addAll(colNo, colName, colCat, colPri, colSubject, colStatus, colCreated, colAction);

        // --- Load data ---
        Runnable loadData = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService.getItTickets(
                statusFilter.getValue(), priorityFilter.getValue(),
                categoryFilter.getValue(), searchField.getText().trim());
            table.getItems().setAll(rows);
            if (rows.isEmpty()) table.setPlaceholder(new Label("No tickets found for the selected filters."));
            refreshItStats.run();
        };
        refreshHolder[0] = loadData;
        loadData.run();
        filterBtn.setOnAction(e -> loadData.run());
        searchField.setOnAction(e -> loadData.run());

        // --- Bottom bar ---
        HBox bottomBar = new HBox(10);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 16; -fx-background-radius:6;");
        refreshBtn.setOnAction(e -> loadData.run());
        bottomBar.getChildren().add(refreshBtn);

        // Auto-refresh table + stats bar every 10 seconds
        javafx.animation.Timeline helpDeskTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> loadData.run()));
        helpDeskTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        helpDeskTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) helpDeskTimer.stop(); });

        layout.getChildren().addAll(header, statsBar, filterRow, table, bottomBar);
        return layout;
    }

    HBox createItStatChip(String label, String value, String color) {
        HBox chip = new HBox(8);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setPadding(new Insets(8, 18, 8, 18));
        chip.setStyle("-fx-background-color:" + color + "18; -fx-background-radius:20;" +
            "-fx-border-color:" + color + "50; -fx-border-width:1; -fx-border-radius:20;");
        Label val = new Label(value);
        val.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        val.setTextFill(Color.web(color));
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", 12));
        lbl.setTextFill(Color.web("#64748b"));
        chip.getChildren().addAll(val, lbl);
        return chip;
    }

    void openTicketUpdateDialog(String[] row, TableView<String[]> table, Runnable onSaved) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Update Ticket — " + row[1]);
        dialog.setWidth(560);
        dialog.setHeight(580);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label titleLbl = new Label("Ticket: " + row[1]);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLbl.setTextFill(Color.web("#0f172a"));

        GridPane info = new GridPane();
        info.setHgap(12); info.setVgap(8);
        info.setPadding(new Insets(12));
        info.setStyle("-fx-background-color:white; -fx-background-radius:8;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
        addItInfoRow(info, 0, "Requester:", row[3] + " (ID: " + row[2] + ")");
        addItInfoRow(info, 1, "Category:",  row[4]);
        addItInfoRow(info, 2, "Priority:",  row[5]);
        addItInfoRow(info, 3, "Subject:",   row[6]);
        addItInfoRow(info, 4, "Created:",   row[8]);
        if (row[9] != null && !row[9].isEmpty()) addItInfoRow(info, 5, "Description:", row[9]);

        Label statusLbl = new Label("Status:");
        statusLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("Open", "In Progress", "Resolved", "Closed");
        statusBox.setValue(row[7]);
        statusBox.setPrefWidth(180);

        Label assignLbl = new Label("Assigned To:");
        assignLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        TextField assignField = new TextField(row[10] != null ? row[10] : "");
        assignField.setPromptText("IT staff name");

        Label resLbl = new Label("Resolution Notes:");
        resLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        TextArea resArea = new TextArea(row[11] != null ? row[11] : "");
        resArea.setPromptText("Describe how the issue was resolved…");
        resArea.setPrefRowCount(4);
        resArea.setWrapText(true);

        statusBox.setOnAction(e -> {
            boolean closing = "Resolved".equals(statusBox.getValue()) || "Closed".equals(statusBox.getValue());
            resArea.setPromptText(closing ? "Required: describe resolution…" : "Optional: add progress notes…");
        });

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button saveBtn = new Button("Save Changes");
        saveBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        saveBtn.setOnAction(e -> {
            String newStatus = statusBox.getValue();
            String resolution = resArea.getText().trim();
            boolean isClosing = "Resolved".equals(newStatus) || "Closed".equals(newStatus);
            if (isClosing && resolution.isEmpty()) {
                d.showAlert("Resolution Required",
                    "Please provide resolution notes when marking a ticket as " + newStatus + ".");
                return;
            }
            boolean ok = com.motorph.payroll.service.DashboardDataService.updateItTicket(
                Integer.parseInt(row[0]), newStatus,
                assignField.getText().trim(), resolution);
            if (ok) {
                row[7]  = newStatus;
                row[10] = assignField.getText().trim();
                row[11] = resolution;
                dialog.close();
                if (onSaved != null) onSaved.run();
                d.showAlert("Ticket Updated", "Ticket " + row[1] + " updated to \"" + newStatus + "\".");
            } else {
                d.showAlert("Error", "Could not update ticket.");
            }
        });

        buttons.getChildren().addAll(saveBtn, cancelBtn);
        layout.getChildren().addAll(titleLbl, info, statusLbl, statusBox, assignLbl, assignField, resLbl, resArea, buttons);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }

    VBox createITSystemMonitorView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "System Monitor", "#22c55e");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        boolean dbOk = d.testDbConnection();
        long[] heap  = com.motorph.payroll.service.SystemMonitorService.getHeapUsageMb();
        long usedMb  = heap[0];
        long maxMb   = heap[1];
        int[] tc     = d.getItTicketCounts();

        VBox dbCard     = createSysMetricCard("Database Connection",
            dbOk ? "● Connected" : "● Disconnected",
            dbOk ? "#22c55e" : "#ef4444");
        VBox memCard    = createSysMetricCard("JVM Memory Usage",
            usedMb + " MB used  /  " + maxMb + " MB max", "#3b82f6");
        VBox empCard    = createSysMetricCard("Registered Employees",
            d.getActualEmployeeCount() + " accounts", "#8b5cf6");
        VBox ticketCard = createSysMetricCard("Ticket Summary",
            "Open: " + tc[0] + "    In Progress: " + tc[1] + "    Resolved Today: " + tc[2], "#f59e0b");
        VBox javaCard   = createSysMetricCard("Java Runtime",
            "Version " + System.getProperty("java.version") + "  —  " + System.getProperty("os.name"), "#64748b");

        HBox row1 = new HBox(16), row2 = new HBox(16);
        row1.setFillHeight(true); row2.setFillHeight(true);
        HBox.setHgrow(dbCard, Priority.ALWAYS); HBox.setHgrow(memCard,  Priority.ALWAYS);
        HBox.setHgrow(empCard,Priority.ALWAYS); HBox.setHgrow(ticketCard,Priority.ALWAYS);
        HBox.setHgrow(javaCard,Priority.ALWAYS);
        row1.getChildren().addAll(dbCard, memCard, empCard);
        row2.getChildren().addAll(ticketCard, javaCard);

        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 16; -fx-background-radius:6;");
        refreshBtn.setOnAction(e -> d.navigateInCurrentTab(createITSystemMonitorView()));

        layout.getChildren().addAll(header, row1, row2, refreshBtn);
        return layout;
    }

    VBox createSysMetricCard(String title, String value, String color) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:" + color + "50; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.07),8,0,0,2);");
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        titleLbl.setTextFill(Color.web("#64748b"));
        Label valueLbl = new Label(value);
        valueLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        valueLbl.setTextFill(Color.web(color));
        valueLbl.setWrapText(true);
        card.getChildren().addAll(titleLbl, valueLbl);
        return card;
    }

    VBox createITDatabaseAdminView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Database Administration", "#8b5cf6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        // ── Stat cards ────────────────────────────────────────────────────────
        Label tableCountLbl = new Label("—");
        Label totalRowsLbl  = new Label("—");
        Label dbSizeLbl     = new Label("—");
        for (Label l : new Label[]{tableCountLbl, totalRowsLbl, dbSizeLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        HBox statsRow = new HBox(20,
            d.buildMaintStatCard("Total Tables",   tableCountLbl, "#8b5cf6"),
            d.buildMaintStatCard("Estimated Rows", totalRowsLbl,  "#3b82f6"),
            d.buildMaintStatCard("Database Size",  dbSizeLbl,     "#22c55e"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── Table browser ─────────────────────────────────────────────────────
        TableView<String[]> tableView = new TableView<>();
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableView.setPrefHeight(380);
        tableView.setStyle("-fx-background-color:white; -fx-background-radius:10;");
        tableView.setPlaceholder(new Label("No tables found."));

        TableColumn<String[], String> tNameCol   = new TableColumn<>("Table Name");
        TableColumn<String[], String> engineCol  = new TableColumn<>("Engine");
        TableColumn<String[], String> rowsCol    = new TableColumn<>("Rows");
        TableColumn<String[], String> sizeCol    = new TableColumn<>("Data Size");
        tNameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 && d.getValue()[0] != null ? d.getValue()[0] : ""));
        engineCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 && d.getValue()[1] != null ? d.getValue()[1] : ""));
        rowsCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 && d.getValue()[2] != null ? d.getValue()[2] : ""));
        sizeCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 3 && d.getValue()[3] != null ? d.getValue()[3] : ""));
        tableView.getColumns().addAll(tNameCol, engineCol, rowsCol, sizeCol);

        javafx.collections.ObservableList<String[]> tableData =
            javafx.collections.FXCollections.observableArrayList();
        tableView.setItems(tableData);

        // ── Action bar ────────────────────────────────────────────────────────
        Label selHint = new Label("\u2190 Select a table to run maintenance operations");
        selHint.setFont(Font.font("Segoe UI", 12));
        selHint.setTextFill(Color.web("#64748b"));

        Button analyzeBtn = new Button("Analyze Table");
        analyzeBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");
        Button optimizeBtn = new Button("Optimize Table");
        optimizeBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");
        Button analyzeAllBtn = new Button("Analyze All Tables");
        analyzeAllBtn.setStyle("-fx-background-color:#8b5cf6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");

        analyzeBtn.setDisable(true);
        optimizeBtn.setDisable(true);

        tableView.getSelectionModel().selectedItemProperty().addListener((obs, ov, sel) -> {
            boolean has = sel != null;
            analyzeBtn.setDisable(!has);
            optimizeBtn.setDisable(!has);
            selHint.setText(has ? "Selected: " + sel[0]
                : "\u2190 Select a table to run maintenance operations");
        });
        analyzeBtn.setOnAction(e -> {
            String[] sel = tableView.getSelectionModel().getSelectedItem();
            if (sel != null) runDbTableOp("ANALYZE", sel[0], selHint);
        });
        optimizeBtn.setOnAction(e -> {
            String[] sel = tableView.getSelectionModel().getSelectedItem();
            if (sel != null) runDbTableOp("OPTIMIZE", sel[0], selHint);
        });
        analyzeAllBtn.setOnAction(e -> {
            java.util.List<String[]> snapshot =
                new java.util.ArrayList<>(tableData);
            new Thread(() -> {
                int done = 0;
                for (String[] row : snapshot) {
                    if (DashboardDataService.analyzeTable(row[0])) done++;
                }
                final int finalDone = done;
                Platform.runLater(() -> {
                    Alert a = new Alert(Alert.AlertType.INFORMATION);
                    a.setTitle("Analyze Complete");
                    a.setHeaderText("Analyze All Tables");
                    a.setContentText(finalDone + " table" +
                        (finalDone == 1 ? "" : "s") + " analyzed successfully.");
                    a.showAndWait();
                });
            }, "analyze-all").start();
        });

        Region actSpacer = new Region();
        HBox.setHgrow(actSpacer, Priority.ALWAYS);
        HBox actionBar = new HBox(12, selHint, actSpacer, analyzeBtn, optimizeBtn, analyzeAllBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(12, 16, 12, 16));
        actionBar.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");

        // ── Background loader ─────────────────────────────────────────────────
        new Thread(() -> {
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            long totalRows = 0, totalSize = 0;
            for (String[] t : DashboardDataService.getDbTableStats()) {
                long r = Long.parseLong(t[2]);
                long s = Long.parseLong(t[3]);
                totalRows += r; totalSize += s;
                rows.add(new String[]{
                    t[0],
                    t[1],
                    String.format("%,d", r),
                    formatDbBytes(s)
                });
            }
            final java.util.List<String[]> fr = rows;
            final long fRows = totalRows, fSize = totalSize;
            Platform.runLater(() -> {
                tableData.setAll(fr);
                tableCountLbl.setText(String.valueOf(fr.size()));
                totalRowsLbl.setText(String.format("%,d", fRows));
                dbSizeLbl.setText(formatDbBytes(fSize));
            });
        }, "db-admin-loader").start();

        layout.getChildren().addAll(header, statsRow, tableView, actionBar);
        return layout;
    }

    VBox createITSecurityView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Security Management — Account & Credential Control", "#dc2626");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        com.motorph.payroll.service.DashboardDataService.ensureUserCredentialsTable();

        javafx.scene.control.TabPane tabs = new javafx.scene.control.TabPane();
        tabs.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        javafx.scene.control.Tab setupTab = new javafx.scene.control.Tab("New Hire Account Setup");
        setupTab.setContent(buildNewHireSetupPane());
        javafx.scene.control.Tab mgmtTab = new javafx.scene.control.Tab("Account Management");
        mgmtTab.setContent(buildAccountMgmtPane());
        tabs.getTabs().addAll(setupTab, mgmtTab);

        layout.getChildren().addAll(header, tabs);
        return layout;
    }

    ScrollPane buildNewHireSetupPane() {
        VBox pane = new VBox(14);
        pane.setPadding(new Insets(16));

        Label info = new Label(
            "Employees listed below do not yet have a custom system account. " +
            "Click 'Create Account' to set an individual login password for the employee.");
        info.setFont(Font.font("Segoe UI", 13));
        info.setTextFill(Color.web("#64748b"));
        info.setWrapText(true);


        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(360);

        TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
        TableColumn<String[], String> cName = new TableColumn<>("Full Name");
        TableColumn<String[], String> cDept = new TableColumn<>("Department");
        TableColumn<String[], String> cRole = new TableColumn<>("Position");
        TableColumn<String[], String> cAct  = new TableColumn<>("Action");

        cId.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cDept.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cRole.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cId.setPrefWidth(100); cName.setPrefWidth(190); cDept.setPrefWidth(160);
        cRole.setPrefWidth(180); cAct.setPrefWidth(130);

        cAct.setCellFactory(col -> new TableCell<String[], String>() {
            final Button btn = new Button("Create Account");
            { btn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 12; -fx-background-radius:4;"); }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                setGraphic(btn);
                btn.setOnAction(e -> {
                    String[] row = getTableView().getItems().get(getIndex());
                    openCreateAccountDialog(row, () -> getTableView().getItems().remove(row));
                });
            }
        });
        table.getColumns().addAll(cId, cName, cDept, cRole, cAct);

        java.util.List<String[]> noCredRows = com.motorph.payroll.service.DashboardDataService.getEmployeesWithoutCredentials();
        table.getItems().setAll(noCredRows);
        if (noCredRows.isEmpty())
            table.setPlaceholder(new Label("All employees have custom system credentials configured."));

        pane.getChildren().addAll(info, table);
        ScrollPane sp = new ScrollPane(pane);
        sp.setFitToWidth(true); sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }

    ScrollPane buildAccountMgmtPane() {
        VBox pane = new VBox(14);
        pane.setPadding(new Insets(16));

        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(10));
        filterRow.setStyle("-fx-background-color:white; -fx-background-radius:8;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All", "Custom Account", "Default Password");
        statusFilter.setValue("All"); statusFilter.setPrefWidth(160);
        TextField search = new TextField();
        search.setPromptText("Search employee…"); search.setPrefWidth(200);
        Button filterBtn = new Button("Apply");
        filterBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-padding:7 16; -fx-background-radius:6;");
        filterRow.getChildren().addAll(new Label("Filter:"), statusFilter, search, filterBtn);

        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(420);

        TableColumn<String[], String> cId      = new TableColumn<>("Emp ID");
        TableColumn<String[], String> cName    = new TableColumn<>("Full Name");
        TableColumn<String[], String> cDept    = new TableColumn<>("Department");
        TableColumn<String[], String> cAcct    = new TableColumn<>("Account Type");
        TableColumn<String[], String> cStatus  = new TableColumn<>("Status");
        TableColumn<String[], String> cCreated = new TableColumn<>("Provisioned");
        TableColumn<String[], String> cAct     = new TableColumn<>("Actions");

        cId.setCellValueFactory(d      -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cName.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cDept.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cAcct.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cStatus.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cCreated.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        cId.setPrefWidth(85); cName.setPrefWidth(155); cDept.setPrefWidth(140);
        cAcct.setPrefWidth(110); cStatus.setPrefWidth(85); cCreated.setPrefWidth(110); cAct.setPrefWidth(155);

        cAcct.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v); setStyle("-fx-text-fill:" + ("Custom".equals(v) ? "#3b82f6" : "#94a3b8") +
                    "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cStatus.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v); setStyle("-fx-text-fill:" + ("Disabled".equals(v) ? "#ef4444" : "#22c55e") +
                    "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cAct.setCellFactory(col -> new TableCell<String[], String>() {
            final Button resetBtn  = new Button("Reset PW");
            final Button toggleBtn = new Button();
            final HBox box = new HBox(5, resetBtn, toggleBtn);
            {
                resetBtn.setStyle("-fx-background-color:#f59e0b; -fx-text-fill:white; -fx-font-size:10; -fx-padding:4 8; -fx-background-radius:4;");
                toggleBtn.setStyle("-fx-text-fill:white; -fx-font-size:10; -fx-padding:4 8; -fx-background-radius:4;");
            }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                String[] row = getTableView().getItems().get(getIndex());
                boolean hasCustom  = "Custom".equals(row[4]);
                boolean isDisabled = "Disabled".equals(row[5]);
                resetBtn.setVisible(hasCustom); resetBtn.setManaged(hasCustom);
                toggleBtn.setText(isDisabled ? "Enable" : "Disable");
                toggleBtn.setStyle("-fx-background-color:" + (isDisabled ? "#22c55e" : "#ef4444") +
                    "; -fx-text-fill:white; -fx-font-size:10; -fx-padding:4 8; -fx-background-radius:4;");
                toggleBtn.setDisable(!hasCustom);
                toggleBtn.setOpacity(hasCustom ? 1.0 : 0.4);
                resetBtn.setOnAction(e -> openResetPasswordDialog(row[0], row[1], getTableView()));
                toggleBtn.setOnAction(e -> {
                    if (!hasCustom) return;
                    String newSt = isDisabled ? "Active" : "Disabled";
                    if (com.motorph.payroll.service.DashboardDataService.toggleAccountStatus(row[0], newSt)) {
                        row[5] = newSt;
                        getTableView().refresh();
                        d.showAlert("Account Updated", row[1] + "'s account is now " + newSt + ".");
                    } else {
                        d.showAlert("Error", "Could not update account status.");
                    }
                });
                setGraphic(box);
            }
        });
        table.getColumns().addAll(cId, cName, cDept, cAcct, cStatus, cCreated, cAct);

        Runnable loadData = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService.getAccountManagementData(
                statusFilter.getValue(), search.getText().trim());
            table.getItems().setAll(rows);
            if (rows.isEmpty()) table.setPlaceholder(new Label("No accounts found."));
        };
        loadData.run();
        filterBtn.setOnAction(e -> loadData.run());
        search.setOnAction(e -> loadData.run());

        HBox requestBar = new HBox();
        requestBar.setAlignment(Pos.CENTER_RIGHT);
        requestBar.setPadding(new Insets(8, 0, 0, 0));
        Button requestAccessBtn = new Button("Request Elevated Access");
        requestAccessBtn.setStyle("-fx-background-color:#dc2626; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 16; -fx-background-radius:6;");
        requestAccessBtn.setOnAction(e -> d.openSubmitAccessRequestDialog(loadData::run));
        requestBar.getChildren().add(requestAccessBtn);

        pane.getChildren().addAll(filterRow, table, requestBar);
        ScrollPane sp = new ScrollPane(pane);
        sp.setFitToWidth(true); sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }

    void openCreateAccountDialog(String[] empRow, Runnable onSuccess) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Create Account — " + empRow[1]);
        dialog.setWidth(480); dialog.setHeight(460);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label("Create System Account");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        title.setTextFill(Color.web("#0f172a"));

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(12); infoGrid.setVgap(8);
        infoGrid.setPadding(new Insets(12));
        infoGrid.setStyle("-fx-background-color:white; -fx-background-radius:8;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
        addItInfoRow(infoGrid, 0, "Employee ID:", empRow[0]);
        addItInfoRow(infoGrid, 1, "Name:",        empRow[1]);
        addItInfoRow(infoGrid, 2, "Department:",  empRow[2]);
        addItInfoRow(infoGrid, 3, "Position:",    empRow[3]);

        Label usernoteLabel = new Label("Login username: " + empRow[0] + "  (employee ID — cannot be changed)");
        usernoteLabel.setFont(Font.font("Segoe UI", 12));
        usernoteLabel.setStyle("-fx-font-style:italic;");
        usernoteLabel.setTextFill(Color.web("#64748b"));

        Label pwLbl = new Label("Initial Password:");
        pwLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField pwField = new PasswordField();
        pwField.setPromptText("Minimum 6 characters");

        Label confirmLbl = new Label("Confirm Password:");
        confirmLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Re-enter password");

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button createBtn = new Button("Create Account");
        createBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        createBtn.setOnAction(e -> {
            String pw = pwField.getText().trim(), confirm = confirmField.getText().trim();
            if (pw.length() < 6) { d.showAlert("Invalid Password", "Password must be at least 6 characters."); return; }
            if (!pw.equals(confirm)) { d.showAlert("Password Mismatch", "Passwords do not match."); return; }
            if (com.motorph.payroll.service.DashboardDataService.createUserAccount(
                    empRow[0], empRow[1], pw, d.currentUser.getFullName())) {
                dialog.close();
                onSuccess.run();
                d.showAlert("Account Created",
                    "System account created for " + empRow[1] + ".\n" +
                    "Username: " + empRow[0] + "\n" +
                    "Communicate the initial password to the employee securely.");
            } else {
                d.showAlert("Error", "Could not create account.");
            }
        });

        buttons.getChildren().addAll(createBtn, cancelBtn);
        layout.getChildren().addAll(title, infoGrid, usernoteLabel, pwLbl, pwField, confirmLbl, confirmField, buttons);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }

    void openResetPasswordDialog(String empId, String empName, TableView<String[]> table) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Reset Password — " + empName);
        dialog.setWidth(420); dialog.setHeight(300);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label("Reset Password: " + empName);
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#0f172a"));

        Label pwLbl = new Label("New Password:");
        pwLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField pwField = new PasswordField();
        pwField.setPromptText("Minimum 6 characters");

        Label confirmLbl = new Label("Confirm Password:");
        confirmLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Re-enter new password");

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button resetBtn = new Button("Reset Password");
        resetBtn.setStyle("-fx-background-color:#f59e0b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        resetBtn.setOnAction(e -> {
            String pw = pwField.getText().trim(), confirm = confirmField.getText().trim();
            if (pw.length() < 6) { d.showAlert("Invalid Password", "Password must be at least 6 characters."); return; }
            if (!pw.equals(confirm)) { d.showAlert("Password Mismatch", "Passwords do not match."); return; }
            if (com.motorph.payroll.service.DashboardDataService.resetUserPassword(empId, pw, d.currentUser.getFullName())) {
                table.refresh(); dialog.close();
                d.showAlert("Password Reset", "Password for " + empName + " has been reset.");
            } else {
                d.showAlert("Not Found", "No custom account found. Provision one first via 'New Hire Account Setup'.");
            }
        });

        buttons.getChildren().addAll(resetBtn, cancelBtn);
        layout.getChildren().addAll(title, pwLbl, pwField, confirmLbl, confirmField, buttons);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }

    VBox createItFeaturePreviewView(String moduleTitle, String description,
                                            String color, String[][] features) {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", moduleTitle, color);
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createDashboardContent()));

        Label badge = new Label("Coming Soon");
        badge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        badge.setTextFill(Color.web("#d97706"));
        badge.setPadding(new Insets(4, 14, 4, 14));
        badge.setStyle("-fx-background-color:#fef3c7; -fx-background-radius:20;" +
            "-fx-border-color:#fbbf24; -fx-border-width:1; -fx-border-radius:20;");
        HBox badgeRow = new HBox(badge);
        badgeRow.setAlignment(Pos.CENTER_LEFT);

        VBox descCard = new VBox(8);
        descCard.setPadding(new Insets(18));
        descCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:" + color + "50; -fx-border-width:1; -fx-border-radius:10;");
        Label descTitle = new Label("Module Overview");
        descTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        descTitle.setTextFill(Color.web(color));
        Label descLbl = new Label(description);
        descLbl.setFont(Font.font("Segoe UI", 13));
        descLbl.setTextFill(Color.web("#334155"));
        descLbl.setWrapText(true);
        descCard.getChildren().addAll(descTitle, descLbl);

        VBox featCard = new VBox(10);
        featCard.setPadding(new Insets(18));
        featCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");
        Label featTitle = new Label("Planned Features");
        featTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        featTitle.setTextFill(Color.web("#0f172a"));
        featCard.getChildren().add(featTitle);

        for (String[] feat : features) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.TOP_LEFT);
            row.setPadding(new Insets(10, 14, 10, 14));
            row.setStyle("-fx-background-color:#f8fafc; -fx-background-radius:8;" +
                "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
            Label dot = new Label("●");
            dot.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            dot.setTextFill(Color.web(color));
            VBox textBox = new VBox(3);
            Label fName = new Label(feat[0]);
            fName.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
            fName.setTextFill(Color.web("#0f172a"));
            Label fDesc = new Label(feat[1]);
            fDesc.setFont(Font.font("Segoe UI", 12));
            fDesc.setTextFill(Color.web("#64748b"));
            fDesc.setWrapText(true);
            textBox.getChildren().addAll(fName, fDesc);
            HBox.setHgrow(textBox, Priority.ALWAYS);
            row.getChildren().addAll(dot, textBox);
            featCard.getChildren().add(row);
        }

        layout.getChildren().addAll(header, badgeRow, descCard, featCard);
        return layout;
    }

    void addItInfoRow(GridPane grid, int row, String label, String value) {
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web("#64748b"));
        Label val = new Label(value != null ? value : "—");
        val.setFont(Font.font("Segoe UI", 12));
        val.setTextFill(Color.web("#0f172a"));
        val.setWrapText(true);
        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
        GridPane.setHgrow(val, Priority.ALWAYS);
    }

    void runDbTableOp(String op, String tableName, Label statusLbl) {
        Platform.runLater(() ->
            statusLbl.setText("Running " + op + " on `" + tableName + "`..."));
        new Thread(() -> {
            final String finalResult = DashboardDataService.runDbTableOp(op, tableName);
            Platform.runLater(() ->
                statusLbl.setText(op + " `" + tableName + "`: " + finalResult));
        }, "db-table-op").start();
    }

    String formatDbBytes(long bytes) {
        if (bytes < 1024L)              return bytes + " B";
        if (bytes < 1024L * 1024)       return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024)return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB",  bytes / (1024.0 * 1024 * 1024));
    }
}
