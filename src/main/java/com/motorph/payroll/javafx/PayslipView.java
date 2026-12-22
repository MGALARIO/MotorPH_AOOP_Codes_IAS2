package com.motorph.payroll.javafx;

import com.motorph.payroll.service.PayslipService;
import com.motorph.payroll.service.impl.PayslipServiceImpl;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import com.motorph.payroll.util.UIUtils;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Payslip view for employees: browse payslip periods, view the formatted payslip,
 * print it, or file a dispute. The payslip display must be initialized before
 * the controls section because the controls can trigger {@code displayPayslip()}
 * during construction.
 */
public class PayslipView {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PayslipView.class);

    
    private final PayslipService payslipService = new PayslipServiceImpl();
    private String currentEmployeeId;
    private ComboBox<String> payslipDateCombo;
    private final java.util.LinkedHashMap<String, String> payslipNoMap = new java.util.LinkedHashMap<>();
    private VBox payslipDisplay;
    private Map<String, Object> currentPayslip;
    
    public void setEmployeeId(String employeeId) {
        this.currentEmployeeId = employeeId;

        // Load payslip dates after employee ID is set
        if (payslipDateCombo != null) {
            loadPayslipDates();
        }
    }

    public VBox createContent() {
        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(30));
        mainContainer.setStyle("-fx-background-color: #f8f9fa;");

        // Initialize payslip display BEFORE controls (controls may trigger displayPayslip)
        payslipDisplay = new VBox(0);
        payslipDisplay.setPadding(new Insets(0));
        payslipDisplay.setStyle("-fx-background-color: white; -fx-border-color: #2c3e50; -fx-border-width: 1;");

        HBox header = createHeader();
        HBox controlsSection = createControlsSection();
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-border-color: transparent;");
        scrollPane.setContent(payslipDisplay);
        
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        
        mainContainer.getChildren().addAll(header, controlsSection, scrollPane);
        
        return mainContainer;
    }

    public Scene createMainScene() {
        return new Scene(createContent(), 900, 700);
    }
    
    private HBox createHeader() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 20, 0));
        
        Label title = new Label("Payslip Management");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#2c3e50"));
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Label employeeInfo = new Label("Employee ID: " + currentEmployeeId);
        employeeInfo.setFont(Font.font("Arial", 16));
        employeeInfo.setTextFill(Color.web("#6c757d"));
        
        header.getChildren().addAll(title, spacer, employeeInfo);
        return header;
    }
    
    private HBox createControlsSection() {
        HBox controls = new HBox(15);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(20));
        controls.setStyle("-fx-background-color: white; -fx-border-radius: 8; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-width: 1;");
        
        Label dateLabel = new Label("Select Payslip Period:");
        dateLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        payslipDateCombo = new ComboBox<>();
        payslipDateCombo.setPrefWidth(200);
        payslipDateCombo.setPromptText("Select payslip period");

        if (currentEmployeeId != null) {
            loadPayslipDates();
        }
        
        payslipDateCombo.setOnAction(e -> {
            String selected = payslipDateCombo.getSelectionModel().getSelectedItem();
            if (selected != null) {
                String payslipNo = payslipNoMap.get(selected);
                if (payslipNo != null) loadPayslip(payslipNo);
            }
        });
        
        Button printBtn = createActionButton("Print", "#007bff");
        printBtn.setOnAction(e -> printPayslip());

        Button exportPdfBtn = createActionButton("Export PDF", "#28a745");
        exportPdfBtn.setOnAction(e -> exportPayslipPdf());
        
        Button disputeBtn = createActionButton("Dispute", "#dc3545");
        disputeBtn.setOnAction(e -> openDisputeDialog());
        
        controls.getChildren().addAll(dateLabel, payslipDateCombo, printBtn, exportPdfBtn, disputeBtn);
        return controls;
    }
    
    private Button createActionButton(String text, String color) {
        Button button = new Button(text);
        button.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-border-radius: 5; -fx-background-radius: 5;");
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color: " + color + "cc; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-border-radius: 5; -fx-background-radius: 5;"));
        button.setOnMouseExited(e -> button.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-border-radius: 5; -fx-background-radius: 5;"));
        return button;
    }
    
    private void loadPayslipDates() {
        payslipNoMap.clear();
        List<Map<String, Object>> payslips = payslipService.getEmployeePayslips(currentEmployeeId);
        ObservableList<String> items = FXCollections.observableArrayList();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        for (Map<String, Object> payslip : payslips) {
            String payslipNo = (String) payslip.get("payslipNo");
            LocalDate start = ((java.sql.Date) payslip.get("periodStartDate")).toLocalDate();
            LocalDate end   = ((java.sql.Date) payslip.get("periodEndDate")).toLocalDate();
            String displayText = start.format(fmt) + " - " + end.format(fmt);
            payslipNoMap.put(displayText, payslipNo);
            items.add(displayText);
        }

        payslipDateCombo.setItems(items);
        if (!items.isEmpty()) {
            payslipDateCombo.getSelectionModel().select(0);

            // Explicitly load the first payslip since setOnAction might not trigger programmatically
            String firstPayslipNo = payslipNoMap.get(items.get(0));
            if (firstPayslipNo != null) {
                loadPayslip(firstPayslipNo);
            }
        } else {
            payslipDisplay.getChildren().setAll(createNoPayslipPlaceholder());
        }
    }
    
    public void refreshPayslipData() {
        if (payslipDateCombo != null && currentEmployeeId != null) {
            String currentSelection = payslipDateCombo.getSelectionModel().getSelectedItem();
            loadPayslipDates();
            if (currentSelection != null && payslipDateCombo.getItems().contains(currentSelection)) {
                payslipDateCombo.getSelectionModel().select(currentSelection);
            } else if (!payslipDateCombo.getItems().isEmpty()) {
                payslipDateCombo.getSelectionModel().select(0);
            }
        }
    }
    
    private Label createNoPayslipPlaceholder() {
        Label lbl = new Label("No payslips found. Payroll must be processed first.");
        lbl.setFont(Font.font("Arial", 14));
        lbl.setTextFill(Color.web("#6c757d"));
        return lbl;
    }
    
    private void loadPayslip(String payslipNo) {
        currentPayslip = payslipService.getPayslipByNumber(payslipNo, currentEmployeeId);
        if (currentPayslip != null) {
            displayPayslip();
        }
    }
    
    private void displayPayslip() {
        payslipDisplay.getChildren().clear();

        if (currentPayslip == null) {
            Label noPayslipLabel = new Label("No payslip data available");
            noPayslipLabel.setFont(Font.font("Arial", 16));
            noPayslipLabel.setTextFill(Color.web("#6c757d"));
            payslipDisplay.getChildren().add(noPayslipLabel);
            return;
        }

        VBox companyHeader    = createCompanyHeader();
        VBox employeeInfo     = createEmployeeInfoSection();
        VBox earningsSection  = createEarningsSection();
        VBox benefitsSection  = createBenefitsSection();
        VBox deductionsSection = createDeductionsSection();
        VBox summarySection   = createSummarySection();

        payslipDisplay.getChildren().addAll(companyHeader, employeeInfo, earningsSection, benefitsSection, deductionsSection, summarySection);
    }
    
    private VBox createCompanyHeader() {
        // Logo on left + company info beside it (matching PDF layout)
        javafx.scene.image.ImageView logoView = new javafx.scene.image.ImageView();
        try {
            java.io.InputStream logoStream = getClass().getResourceAsStream("/images/motorph-logo.png");
            if (logoStream != null) {
                logoView.setImage(new javafx.scene.image.Image(logoStream));
                logoView.setFitWidth(80);
                logoView.setFitHeight(60);
                logoView.setPreserveRatio(true);
            }
        } catch (Exception ignored) { log.error("[PayslipView] " + ignored.getMessage()); }

        VBox companyInfo = new VBox(2);
        Label companyName = new Label("MotorPH");
        companyName.setFont(Font.font("SansSerif", FontWeight.BOLD, 20));
        companyName.setTextFill(Color.web("#2c3e50"));

        Label address = new Label("7 Jupiter Avenue cor. F. Sandoval Jr., Bagong Nayon, Quezon City");
        address.setFont(Font.font("SansSerif", 10));
        address.setTextFill(Color.web("#6c757d"));

        Label phone = new Label("Phone: (028) 911-5071 / (028) 911-5072 / (028) 911-5073");
        phone.setFont(Font.font("SansSerif", 10));
        phone.setTextFill(Color.web("#6c757d"));

        Label email = new Label("Email: corporate@motorph.com");
        email.setFont(Font.font("SansSerif", 10));
        email.setTextFill(Color.web("#6c757d"));

        companyInfo.getChildren().addAll(companyName, address, phone, email);

        HBox logoRow = new HBox(15);
        logoRow.setAlignment(Pos.CENTER_LEFT);
        logoRow.getChildren().addAll(logoView, companyInfo);

        Separator divider = new Separator();
        divider.setStyle("-fx-padding: 4 0 4 0;");

        Label payslipTitle = new Label("EMPLOYEE PAYSLIP");
        payslipTitle.setFont(Font.font("SansSerif", FontWeight.BOLD, 16));
        payslipTitle.setTextFill(Color.web("#2c3e50"));
        payslipTitle.setAlignment(Pos.CENTER);
        payslipTitle.setMaxWidth(Double.MAX_VALUE);

        VBox header = new VBox(8);
        header.setPadding(new Insets(15, 20, 10, 20));
        header.getChildren().addAll(logoRow, divider, payslipTitle);
        return header;
    }

    private GridPane createStandardGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(6);
        grid.setPadding(new Insets(8, 15, 8, 15));
        grid.setMaxWidth(Double.MAX_VALUE);
        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setPercentWidth(50);
        labelCol.setMinWidth(0);
        labelCol.setFillWidth(true);
        ColumnConstraints valueCol = new ColumnConstraints();
        valueCol.setPercentWidth(50);
        valueCol.setMinWidth(0);
        valueCol.setFillWidth(true);
        grid.getColumnConstraints().addAll(labelCol, valueCol);
        return grid;
    }

    private VBox createEmployeeInfoSection() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(6);
        grid.setPadding(new Insets(10, 15, 10, 15));
        grid.setMaxWidth(Double.MAX_VALUE);

        ColumnConstraints col1 = new ColumnConstraints(); col1.setPercentWidth(20);
        ColumnConstraints col2 = new ColumnConstraints(); col2.setPercentWidth(30);
        ColumnConstraints col3 = new ColumnConstraints(); col3.setPercentWidth(22);
        ColumnConstraints col4 = new ColumnConstraints(); col4.setPercentWidth(28);
        grid.getColumnConstraints().addAll(col1, col2, col3, col4);

        java.sql.Date startDate = (java.sql.Date) currentPayslip.get("periodStartDate");
        java.sql.Date endDate = (java.sql.Date) currentPayslip.get("periodEndDate");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        String position = (String) currentPayslip.get("employeePosition");
        String department = (String) currentPayslip.get("department");

        // Row 0: PAYSLIP NO | value | PERIOD START DATE | value
        addInfoLabel(grid, 0, 0, "PAYSLIP NO");
        addInfoValue(grid, 0, 1, (String) currentPayslip.get("payslipNo"));
        addInfoLabel(grid, 0, 2, "PERIOD START DATE");
        addInfoValue(grid, 0, 3, startDate.toLocalDate().format(formatter));

        // Row 1: EMPLOYEE ID | value | PERIOD END DATE | value
        addInfoLabel(grid, 1, 0, "EMPLOYEE ID");
        addInfoValue(grid, 1, 1, (String) currentPayslip.get("empId"));
        addInfoLabel(grid, 1, 2, "PERIOD END DATE");
        addInfoValue(grid, 1, 3, endDate.toLocalDate().format(formatter));

        // Row 2: EMPLOYEE NAME | value | POSITION | value
        addInfoLabel(grid, 2, 0, "EMPLOYEE NAME");
        addInfoValue(grid, 2, 1, (String) currentPayslip.get("employeeName"));
        addInfoLabel(grid, 2, 2, "POSITION");
        addInfoValue(grid, 2, 3, position);

        // Row 3: blank | blank | DEPARTMENT | value
        addInfoLabel(grid, 3, 2, "DEPARTMENT");
        addInfoValue(grid, 3, 3, department);

        VBox wrapper = new VBox(grid);
        wrapper.setPadding(Insets.EMPTY);
        return wrapper;
    }

    private void addInfoLabel(GridPane grid, int row, int col, String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("SansSerif", FontWeight.BOLD, 10));
        lbl.setTextFill(Color.web("#495057"));
        grid.add(lbl, col, row);
    }

    private void addInfoValue(GridPane grid, int row, int col, String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("SansSerif", 10));
        lbl.setTextFill(Color.web("#212529"));
        grid.add(lbl, col, row);
    }

    private VBox createEarningsSection() {
        GridPane grid = createStandardGrid();

        double monthlyRate   = (Double)  currentPayslip.get("monthlyRate");
        double dailyRate     = (Double)  currentPayslip.get("dailyRate");
        int    daysWorked    = (Integer) currentPayslip.get("daysWorked");
        double overtimeHours = (Double)  currentPayslip.get("overtime");

        int row = 0;
        addAmountRow(grid, row++, "Monthly Salary",   monthlyRate);
        addAmountRow(grid, row++, "Daily Rate",       dailyRate);
        addPlainRow(grid, row++, "Days Worked",       String.valueOf(daysWorked));
        addPlainRow(grid, row++, "Overtime",          String.format("%.0f", overtimeHours));
        addSeparator(grid, row++);
        addAmountRow(grid, row,   "GROSS INCOME",     (Double) currentPayslip.get("grossIncome"), true);

        return createSection("EARNINGS", grid);
    }

    private VBox createBenefitsSection() {
        GridPane grid = createStandardGrid();

        int row = 0;
        addAmountRow(grid, row++, "Rice Subsidy",       (Double) currentPayslip.get("riceSubsidy"));
        addAmountRow(grid, row++, "Phone Allowance",    (Double) currentPayslip.get("phoneAllowance"));
        addAmountRow(grid, row++, "Clothing Allowance", (Double) currentPayslip.get("clothingAllowance"));
        addSeparator(grid, row++);
        addAmountRow(grid, row,   "TOTAL",              (Double) currentPayslip.get("totalBenefits"), true);

        return createSection("BENEFITS", grid);
    }

    private void addAmountRow(GridPane grid, int row, String label, Double amount) {
        addAmountRow(grid, row, label, amount, false);
    }

    private void addAmountRow(GridPane grid, int row, String label, Double amount, boolean isBold) {
        Label labelNode = new Label(label);
        labelNode.setFont(Font.font("SansSerif", isBold ? FontWeight.BOLD : FontWeight.NORMAL, 11));
        labelNode.setTextFill(Color.web(isBold ? "#212529" : "#495057"));
        labelNode.setMinWidth(0);
        labelNode.setMaxWidth(Double.MAX_VALUE);

        Label amountNode = new Label(String.format("₱%,.2f", amount));
        amountNode.setFont(Font.font("SansSerif", isBold ? FontWeight.BOLD : FontWeight.NORMAL, 11));
        amountNode.setTextFill(Color.web("#212529"));
        amountNode.setMaxWidth(Double.MAX_VALUE);
        amountNode.setAlignment(Pos.CENTER_RIGHT);

        grid.add(labelNode, 0, row);
        grid.add(amountNode, 1, row);
    }

    private void addPlainRow(GridPane grid, int row, String label, String value) {
        Label labelNode = new Label(label);
        labelNode.setFont(Font.font("SansSerif", FontWeight.NORMAL, 11));
        labelNode.setTextFill(Color.web("#495057"));
        labelNode.setMinWidth(0);
        labelNode.setMaxWidth(Double.MAX_VALUE);

        Label valueNode = new Label(value);
        valueNode.setFont(Font.font("SansSerif", 11));
        valueNode.setTextFill(Color.web("#212529"));
        valueNode.setMaxWidth(Double.MAX_VALUE);
        valueNode.setAlignment(Pos.CENTER_RIGHT);

        grid.add(labelNode, 0, row);
        grid.add(valueNode, 1, row);
    }

    private void addSeparator(GridPane grid, int row) {
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #adb5bd;");
        GridPane.setColumnSpan(sep, 2);
        grid.add(sep, 0, row);
    }

    private VBox createDeductionsSection() {
        GridPane grid = createStandardGrid();

        addAmountRow(grid, 0, "Social Security System", (Double) currentPayslip.get("socialSecuritySystem"));
        addAmountRow(grid, 1, "Philhealth", (Double) currentPayslip.get("philhealth"));
        addAmountRow(grid, 2, "Pag-Ibig", (Double) currentPayslip.get("pagIbig"));
        addAmountRow(grid, 3, "Withholding Tax", (Double) currentPayslip.get("withholdingTax"));
        addSeparator(grid, 4);
        addAmountRow(grid, 5, "TOTAL DEDUCTIONS", (Double) currentPayslip.get("totalDeductions"), true);

        return createSection("DEDUCTIONS", grid);
    }

    private VBox createSummarySection() {
        GridPane grid = createStandardGrid();

        double grossIncome = (Double) currentPayslip.get("grossIncome");
        double totalBenefits = (Double) currentPayslip.get("totalBenefits");
        double totalDeductions = (Double) currentPayslip.get("totalDeductions");
        double takeHomePay = (Double) currentPayslip.get("takeHomePay");

        addAmountRow(grid, 0, "Gross Income", grossIncome);
        addAmountRow(grid, 1, "Benefits", totalBenefits);
        addAmountRow(grid, 2, "Deductions", totalDeductions);
        addSeparator(grid, 3);

        Label netPayLabel = new Label("TAKE HOME PAY");
        netPayLabel.setFont(Font.font("SansSerif", FontWeight.BOLD, 13));
        netPayLabel.setTextFill(Color.web("#2c3e50"));
        netPayLabel.setMinWidth(0);
        netPayLabel.setMaxWidth(Double.MAX_VALUE);

        Label netPayValue = new Label(String.format("₱%,.2f", takeHomePay));
        netPayValue.setFont(Font.font("SansSerif", FontWeight.BOLD, 13));
        netPayValue.setTextFill(Color.web("#28a745"));
        netPayValue.setMaxWidth(Double.MAX_VALUE);
        netPayValue.setAlignment(Pos.CENTER_RIGHT);

        grid.add(netPayLabel, 0, 4);
        grid.add(netPayValue, 1, 4);

        return createSummaryBox(grid);
    }

    private VBox createSection(String title, GridPane content) {
        VBox section = new VBox(0);
        section.setMaxWidth(Double.MAX_VALUE);
        content.setMaxWidth(Double.MAX_VALUE);

        // Section header bar matching PDF gray background
        Label sectionTitle = new Label("  " + title);
        sectionTitle.setFont(Font.font("SansSerif", FontWeight.BOLD, 12));
        sectionTitle.setTextFill(Color.web("#212529"));
        sectionTitle.setMaxWidth(Double.MAX_VALUE);
        sectionTitle.setPadding(new Insets(6, 10, 6, 10));
        sectionTitle.setStyle("-fx-background-color: #E8ECF0;");

        section.getChildren().addAll(sectionTitle, content);
        return section;
    }

    private VBox createSummaryBox(GridPane content) {
        VBox section = new VBox(0);
        section.setMaxWidth(Double.MAX_VALUE);
        content.setMaxWidth(Double.MAX_VALUE);

        // Dark header bar matching PDF
        Label sectionTitle = new Label("  SUMMARY");
        sectionTitle.setFont(Font.font("SansSerif", FontWeight.BOLD, 12));
        sectionTitle.setTextFill(Color.WHITE);
        sectionTitle.setMaxWidth(Double.MAX_VALUE);
        sectionTitle.setPadding(new Insets(6, 10, 6, 10));
        sectionTitle.setStyle("-fx-background-color: #2c3e50;");

        section.getChildren().addAll(sectionTitle, content);
        return section;
    }
    
    private void printPayslip() {
        if (currentPayslip == null) {
            showAlert("No Payslip Selected", "Please select a payslip period first.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Print Payslip");
        confirmDialog.setHeaderText("Print Payslip Confirmation");
        confirmDialog.setContentText("Are you sure you want to print the payslip for "
                + currentPayslip.get("employeeName") + "?");

        confirmDialog.showAndWait().ifPresent(response -> {
            if (response != ButtonType.OK) return;

            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                showAlert("Print Error", "Could not create a print job. Check your printer settings.", Alert.AlertType.ERROR);
                return;
            }

            if (!job.showPrintDialog(null)) return;

            javafx.print.PageLayout pageLayout = job.getJobSettings().getPageLayout();
            double printW = pageLayout.getPrintableWidth();
            double printH = pageLayout.getPrintableHeight();

            // Build content at the printable width so nothing overflows.
            VBox printContent = new VBox(0);
            printContent.setPadding(new Insets(0));
            printContent.setStyle("-fx-background-color: white;");
            printContent.setPrefWidth(printW);
            printContent.setMaxWidth(printW);
            printContent.setMinWidth(printW);
            printContent.getChildren().addAll(
                createPrintCompanyHeader(),
                createPrintEmployeeInfoSection(),
                createPrintEarningsSection(),
                createPrintBenefitsSection(),
                createPrintDeductionsSection(),
                createPrintSummarySection()
            );

            // Force full CSS + layout in a hidden Scene.
            javafx.scene.layout.Pane hiddenPane = new javafx.scene.layout.Pane(printContent);
            new javafx.scene.Scene(hiddenPane, printW, printH * 2);
            printContent.applyCss();
            printContent.resize(printW, printContent.prefHeight(printW));
            printContent.layout();

            double nodeH = printContent.getHeight();
            hiddenPane.getChildren().clear();

            // Scale to fit if content is taller than page; otherwise use 1:1.
            double scale = nodeH > printH ? printH / nodeH : 1.0;

            javafx.scene.Group printGroup = new javafx.scene.Group(printContent);
            printGroup.getTransforms().setAll(
                    new javafx.scene.transform.Affine(scale, 0, 0, 0, scale, 0));

            boolean printed = job.printPage(pageLayout, printGroup);
            if (printed) {
                job.endJob();
                showAlert("Print Success", "Payslip printed successfully!", Alert.AlertType.INFORMATION);
            } else {
                showAlert("Print Failed", "Failed to print payslip.", Alert.AlertType.ERROR);
            }
        });
    }

    // ===================== Print-specific builders (compact, no overflow) =====================

    private VBox createPrintCompanyHeader() {
        javafx.scene.image.ImageView logoView = new javafx.scene.image.ImageView();
        try {
            java.io.InputStream logoStream = getClass().getResourceAsStream("/images/motorph-logo.png");
            if (logoStream != null) {
                logoView.setImage(new javafx.scene.image.Image(logoStream));
                logoView.setFitWidth(60);
                logoView.setFitHeight(45);
                logoView.setPreserveRatio(true);
            }
        } catch (Exception ignored) { log.error("[PayslipView] " + ignored.getMessage()); }

        VBox companyInfo = new VBox(1);
        Label companyName = new Label("MotorPH");
        companyName.setFont(Font.font("SansSerif", FontWeight.BOLD, 14));
        Label addr = new Label("7 Jupiter Avenue cor. F. Sandoval Jr., Bagong Nayon, Quezon City");
        addr.setFont(Font.font("SansSerif", 8));
        addr.setTextFill(Color.web("#6c757d"));
        Label ph = new Label("Phone: (028) 911-5071 / (028) 911-5072 / (028) 911-5073");
        ph.setFont(Font.font("SansSerif", 8));
        ph.setTextFill(Color.web("#6c757d"));
        Label em = new Label("Email: corporate@motorph.com");
        em.setFont(Font.font("SansSerif", 8));
        em.setTextFill(Color.web("#6c757d"));
        companyInfo.getChildren().addAll(companyName, addr, ph, em);

        HBox logoRow = new HBox(10);
        logoRow.setAlignment(Pos.CENTER_LEFT);
        logoRow.getChildren().addAll(logoView, companyInfo);

        Separator divider = new Separator();

        Label title = new Label("EMPLOYEE PAYSLIP");
        title.setFont(Font.font("SansSerif", FontWeight.BOLD, 12));
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(Double.MAX_VALUE);

        VBox header = new VBox(4);
        header.setPadding(new Insets(8, 10, 4, 10));
        header.getChildren().addAll(logoRow, divider, title);
        return header;
    }

    private VBox createPrintEmployeeInfoSection() {
        GridPane grid = new GridPane();
        grid.setHgap(6);
        grid.setVgap(4);
        grid.setPadding(new Insets(6, 10, 6, 10));

        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(22);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(28);
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(24);
        ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(26);
        grid.getColumnConstraints().addAll(c1, c2, c3, c4);

        java.sql.Date startDate = (java.sql.Date) currentPayslip.get("periodStartDate");
        java.sql.Date endDate = (java.sql.Date) currentPayslip.get("periodEndDate");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        String pos = (String) currentPayslip.get("employeePosition");
        String dept = (String) currentPayslip.get("department");

        // Row 0: PAYSLIP NO | value | PERIOD START DATE | value
        addPrintInfoLabel(grid, 0, 0, "PAYSLIP NO");
        addPrintInfoValue(grid, 0, 1, (String) currentPayslip.get("payslipNo"));
        addPrintInfoLabel(grid, 0, 2, "PERIOD START DATE");
        addPrintInfoValue(grid, 0, 3, startDate.toLocalDate().format(fmt));

        // Row 1: EMPLOYEE ID | value | PERIOD END DATE | value
        addPrintInfoLabel(grid, 1, 0, "EMPLOYEE ID");
        addPrintInfoValue(grid, 1, 1, (String) currentPayslip.get("empId"));
        addPrintInfoLabel(grid, 1, 2, "PERIOD END DATE");
        addPrintInfoValue(grid, 1, 3, endDate.toLocalDate().format(fmt));

        // Row 2: EMPLOYEE NAME | value | POSITION | value
        addPrintInfoLabel(grid, 2, 0, "EMPLOYEE NAME");
        addPrintInfoValue(grid, 2, 1, (String) currentPayslip.get("employeeName"));
        addPrintInfoLabel(grid, 2, 2, "POSITION");
        addPrintInfoValue(grid, 2, 3, pos);

        // Row 3: blank | blank | DEPARTMENT | value
        addPrintInfoLabel(grid, 3, 2, "DEPARTMENT");
        addPrintInfoValue(grid, 3, 3, dept);

        VBox wrapper = new VBox(grid);
        wrapper.setPadding(Insets.EMPTY);
        return wrapper;
    }

    private void addPrintInfoLabel(GridPane g, int r, int c, String t) {
        Label l = new Label(t);
        l.setFont(Font.font("SansSerif", FontWeight.BOLD, 8));
        l.setTextFill(Color.web("#495057"));
        l.setWrapText(true);
        g.add(l, c, r);
    }

    private void addPrintInfoValue(GridPane g, int r, int c, String t) {
        Label l = new Label(t);
        l.setFont(Font.font("SansSerif", 8));
        l.setWrapText(true);
        g.add(l, c, r);
    }

    private GridPane createPrintGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(3);
        grid.setPadding(new Insets(4, 10, 4, 10));
        ColumnConstraints lc = new ColumnConstraints(); lc.setPercentWidth(55);
        ColumnConstraints vc = new ColumnConstraints(); vc.setPercentWidth(45);
        grid.getColumnConstraints().addAll(lc, vc);
        return grid;
    }

    private void addPrintAmountRow(GridPane g, int row, String label, Double amount, boolean bold) {
        Label lb = new Label(label);
        lb.setFont(Font.font("SansSerif", bold ? FontWeight.BOLD : FontWeight.NORMAL, 9));
        lb.setMaxWidth(Double.MAX_VALUE);

        Label val = new Label(String.format("₱%,.2f", amount));
        val.setFont(Font.font("SansSerif", bold ? FontWeight.BOLD : FontWeight.NORMAL, 9));
        val.setMaxWidth(Double.MAX_VALUE);
        val.setAlignment(Pos.CENTER_RIGHT);

        g.add(lb, 0, row);
        g.add(val, 1, row);
    }

    private void addPrintPlainRow(GridPane g, int row, String label, String value) {
        Label lb = new Label(label);
        lb.setFont(Font.font("SansSerif", 9));
        lb.setMaxWidth(Double.MAX_VALUE);

        Label val = new Label(value);
        val.setFont(Font.font("SansSerif", 9));
        val.setMaxWidth(Double.MAX_VALUE);
        val.setAlignment(Pos.CENTER_RIGHT);

        g.add(lb, 0, row);
        g.add(val, 1, row);
    }

    private void addPrintSep(GridPane g, int row) {
        Separator s = new Separator();
        GridPane.setColumnSpan(s, 2);
        g.add(s, 0, row);
    }

    private VBox createPrintSection(String title, GridPane content) {
        Label hdr = new Label("  " + title);
        hdr.setFont(Font.font("SansSerif", FontWeight.BOLD, 9));
        hdr.setMaxWidth(Double.MAX_VALUE);
        hdr.setPadding(new Insets(3, 8, 3, 8));
        hdr.setStyle("-fx-background-color: #E8ECF0;");
        VBox box = new VBox(0, hdr, content);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private VBox createPrintEarningsSection() {
        GridPane g = createPrintGrid();
        int r = 0;
        addPrintAmountRow(g, r++, "Monthly Salary", (Double) currentPayslip.get("monthlyRate"), false);
        addPrintAmountRow(g, r++, "Daily Rate", (Double) currentPayslip.get("dailyRate"), false);
        addPrintPlainRow(g, r++, "Days Worked", String.valueOf(currentPayslip.get("daysWorked")));
        addPrintPlainRow(g, r++, "Overtime", String.format("%.0f", (Double) currentPayslip.get("overtime")));
        addPrintSep(g, r++);
        addPrintAmountRow(g, r, "GROSS INCOME", (Double) currentPayslip.get("grossIncome"), true);
        return createPrintSection("EARNINGS", g);
    }

    private VBox createPrintBenefitsSection() {
        GridPane g = createPrintGrid();
        int r = 0;
        addPrintAmountRow(g, r++, "Rice Subsidy", (Double) currentPayslip.get("riceSubsidy"), false);
        addPrintAmountRow(g, r++, "Phone Allowance", (Double) currentPayslip.get("phoneAllowance"), false);
        addPrintAmountRow(g, r++, "Clothing Allowance", (Double) currentPayslip.get("clothingAllowance"), false);
        addPrintSep(g, r++);
        addPrintAmountRow(g, r, "TOTAL", (Double) currentPayslip.get("totalBenefits"), true);
        return createPrintSection("BENEFITS", g);
    }

    private VBox createPrintDeductionsSection() {
        GridPane g = createPrintGrid();
        int r = 0;
        addPrintAmountRow(g, r++, "Social Security System", (Double) currentPayslip.get("socialSecuritySystem"), false);
        addPrintAmountRow(g, r++, "Philhealth", (Double) currentPayslip.get("philhealth"), false);
        addPrintAmountRow(g, r++, "Pag-Ibig", (Double) currentPayslip.get("pagIbig"), false);
        addPrintAmountRow(g, r++, "Withholding Tax", (Double) currentPayslip.get("withholdingTax"), false);
        addPrintSep(g, r++);
        addPrintAmountRow(g, r, "TOTAL DEDUCTIONS", (Double) currentPayslip.get("totalDeductions"), true);
        return createPrintSection("DEDUCTIONS", g);
    }

    private VBox createPrintSummarySection() {
        GridPane g = createPrintGrid();
        addPrintAmountRow(g, 0, "Gross Income", (Double) currentPayslip.get("grossIncome"), false);
        addPrintAmountRow(g, 1, "Benefits", (Double) currentPayslip.get("totalBenefits"), false);
        addPrintAmountRow(g, 2, "Deductions", (Double) currentPayslip.get("totalDeductions"), false);
        addPrintSep(g, 3);

        Label lbl = new Label("TAKE HOME PAY");
        lbl.setFont(Font.font("SansSerif", FontWeight.BOLD, 10));
        lbl.setMaxWidth(Double.MAX_VALUE);
        Label val = new Label(String.format("₱%,.2f", (Double) currentPayslip.get("takeHomePay")));
        val.setFont(Font.font("SansSerif", FontWeight.BOLD, 10));
        val.setMaxWidth(Double.MAX_VALUE);
        val.setAlignment(Pos.CENTER_RIGHT);
        val.setTextFill(Color.web("#28a745"));
        g.add(lbl, 0, 4);
        g.add(val, 1, 4);

        Label hdr = new Label("  SUMMARY");
        hdr.setFont(Font.font("SansSerif", FontWeight.BOLD, 9));
        hdr.setTextFill(Color.WHITE);
        hdr.setMaxWidth(Double.MAX_VALUE);
        hdr.setPadding(new Insets(3, 8, 3, 8));
        hdr.setStyle("-fx-background-color: #2c3e50;");
        VBox box = new VBox(0, hdr, g);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
    
    private void exportPayslipPdf() {
        if (currentPayslip == null) {
            showAlert("No Payslip Selected", "Please select a payslip period first.", Alert.AlertType.WARNING);
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setTitle("Save Payslip PDF");
        fc.setInitialFileName("Payslip_" + currentPayslip.get("empId") + "_" + currentPayslip.get("payslipNo") + ".pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File file = fc.showSaveDialog(null);
        if (file == null) return;

        com.motorph.payroll.service.ReportService reportService = new com.motorph.payroll.service.ReportService();
        if (reportService.generatePayslipPdf(currentPayslip, file)) {
            showAlert("PDF Exported", "Payslip saved to:\n" + file.getAbsolutePath(), Alert.AlertType.INFORMATION);
        } else {
            showAlert("Export Failed", "Could not generate the payslip PDF.", Alert.AlertType.ERROR);
        }
    }

    private void openDisputeDialog() {
        if (currentPayslip == null) {
            showAlert("No Payslip Selected", "Please select a payslip period first.", Alert.AlertType.WARNING);
            return;
        }

        Stage disputeStage = new Stage();
        disputeStage.initModality(Modality.APPLICATION_MODAL);
        disputeStage.setTitle("Payslip Dispute");
        disputeStage.setWidth(520);
        disputeStage.setHeight(460);

        VBox layout = new VBox(15);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");

        Label title = new Label("File Payslip Dispute");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#2c3e50"));

        Label payslipRef = new Label("Payslip: " + currentPayslip.get("payslipNo"));
        payslipRef.setFont(Font.font("Arial", 13));
        payslipRef.setTextFill(Color.web("#6c757d"));

        Label reasonLabel = new Label("Reason for Dispute:");
        reasonLabel.setFont(Font.font("Arial", FontWeight.BOLD, 13));

        TextArea disputeReason = new TextArea();
        disputeReason.setPromptText("Please describe the issue with your payslip...");
        disputeReason.setPrefRowCount(5);
        disputeReason.setWrapText(true);

        final List<File> attachedFiles = new java.util.ArrayList<>();
        Label attachLabel = new Label("No documents attached.");
        attachLabel.setFont(Font.font("Arial", 12));
        attachLabel.setTextFill(Color.web("#6c757d"));

        Button attachBtn = new Button("Attach Documents");
        attachBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 6 14;");
        attachBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Supporting Documents");
            fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Documents", "*.pdf", "*.png", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
            );
            List<File> files = fc.showOpenMultipleDialog(disputeStage);
            if (files != null && !files.isEmpty()) {
                attachedFiles.clear();
                attachedFiles.addAll(files);
                attachLabel.setText(files.size() + " file(s): " +
                    files.stream().map(File::getName).collect(java.util.stream.Collectors.joining(", ")));
            }
        });

        HBox attachRow = new HBox(10);
        attachRow.setAlignment(Pos.CENTER_LEFT);
        attachRow.getChildren().addAll(attachBtn, attachLabel);

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        Button submitBtn = new Button("Submit Dispute");
        submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18;");
        submitBtn.setOnAction(e -> {
            String reason = disputeReason.getText().trim();
            if (reason.isEmpty()) {
                showAlert("Empty Reason", "Please provide a reason for the dispute.", Alert.AlertType.WARNING);
                return;
            }
            if (saveDisputeToDatabase(
                    (String) currentPayslip.get("payslipNo"),
                    (String) currentPayslip.get("empId"),
                    reason, attachedFiles)) {
                showAlert("Dispute Submitted", "Your dispute has been submitted and will be reviewed by HR/Finance.", Alert.AlertType.INFORMATION);
                disputeStage.close();
            } else {
                showAlert("Submission Failed", "Could not save your dispute. Please try again.", Alert.AlertType.ERROR);
            }
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding: 8 18;");
        cancelBtn.setOnAction(e -> disputeStage.close());

        buttons.getChildren().addAll(submitBtn, cancelBtn);
        layout.getChildren().addAll(title, payslipRef, reasonLabel, disputeReason, attachRow, buttons);

        Scene scene = new Scene(layout);
        disputeStage.setScene(scene);
        disputeStage.show();
    }

    private boolean saveDisputeToDatabase(String payslipNo, String empId, String reason, List<File> attachments) {
        List<String> attachmentNames = attachments.isEmpty() ? List.of() :
            attachments.stream().map(File::getName).collect(java.util.stream.Collectors.toList());
        
        return payslipService.saveDisputeToDatabase(payslipNo, empId, reason, attachmentNames);
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        UIUtils.showAlert(type, title, message);
    }
}
