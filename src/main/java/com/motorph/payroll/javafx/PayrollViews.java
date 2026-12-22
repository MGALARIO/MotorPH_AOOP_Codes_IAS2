package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDate;
import com.motorph.payroll.service.DashboardDataService;
import javafx.scene.control.TableCell;
import javafx.application.Platform;
import com.motorph.payroll.javafx.BaseDashboard.PayrollAdjustmentRecord;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class PayrollViews {

    private final BaseDashboard d;

    PayrollViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createPayrollProcessingView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color: #f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Payroll Processing & Calculation", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createFinanceDepartmentDashboard()));
        
        HBox periodBox = new HBox(15);
        periodBox.setAlignment(Pos.CENTER_LEFT);
        periodBox.setPadding(new Insets(10, 0, 10, 0));
        
        Label periodLabel = new Label("Payroll Period:");
        periodLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        
        DatePicker startDatePicker = new DatePicker(LocalDate.now().withDayOfMonth(1));
        startDatePicker.setPromptText("Start Date");
        
        DatePicker endDatePicker = new DatePicker(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()));
        endDatePicker.setPromptText("End Date");
        
        Button generateBtn = new Button("Generate Payroll");
        generateBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5;");
        
        Button saveBtn = new Button("Save to Database");
        saveBtn.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5;");
        saveBtn.setDisable(true);
        
        periodBox.getChildren().addAll(periodLabel, startDatePicker, new Label("to"), endDatePicker, generateBtn, saveBtn);
        
        HBox summaryBox = new HBox(15);
        summaryBox.setAlignment(Pos.CENTER);
        summaryBox.setPadding(new Insets(10, 0, 10, 0));
        
        VBox totalEmployeesCard = createPayrollSummaryCard("Total Employees", "0", "#3b82f6");
        VBox grossPayrollCard = createPayrollSummaryCard("Gross Payroll", "₱0.00", "#22c55e");
        VBox totalDeductionsCard = createPayrollSummaryCard("Total Deductions", "₱0.00", "#dc2626");
        VBox netPayrollCard = createPayrollSummaryCard("Net Payroll", "₱0.00", "#008080");
        
        summaryBox.getChildren().addAll(totalEmployeesCard, grossPayrollCard, totalDeductionsCard, netPayrollCard);
        
        // Payroll Results Table with comprehensive columns
        TableView<PayrollResultData> payrollTable = new TableView<>();
        payrollTable.setPrefHeight(450);
        payrollTable.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 8; " +
            "-fx-background-radius: 8; " +
            "-fx-table-cell-border-color: #e2e8f0;"
        );
        payrollTable.setSelectionModel(null);
        
        // Define columns in logical order matching Hopya's bulk payslip generation
        
        // Basic Information
        TableColumn<PayrollResultData, String> payslipCol = new TableColumn<>("Payslip No");
        payslipCol.setPrefWidth(100);
        payslipCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().payslipNo));
        payslipCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> empIdCol = new TableColumn<>("Emp ID");
        empIdCol.setPrefWidth(70);
        empIdCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().employeeId));
        empIdCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> nameCol = new TableColumn<>("Employee Name");
        nameCol.setPrefWidth(140);
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().employeeName));
        
        // Salary Information
        TableColumn<PayrollResultData, String> basicSalaryCol = new TableColumn<>("Monthly Salary");
        basicSalaryCol.setPrefWidth(110);
        basicSalaryCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().basicPay)));
        basicSalaryCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> dailyRateCol = new TableColumn<>("Daily Rate");
        dailyRateCol.setPrefWidth(90);
        dailyRateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().dailyRate)));
        dailyRateCol.setStyle("-fx-alignment: CENTER;");
        
        // Attendance
        TableColumn<PayrollResultData, String> daysCol = new TableColumn<>("Days Worked");
        daysCol.setPrefWidth(90);
        daysCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.valueOf(d.getValue().daysWorked)));
        daysCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> otCol = new TableColumn<>("OT Hrs");
        otCol.setPrefWidth(70);
        otCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("%.2f", d.getValue().overtimeHours)));
        otCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> grossCol = new TableColumn<>("Gross Income");
        grossCol.setPrefWidth(110);
        grossCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().grossIncome)));
        grossCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
        
        // Benefits Section
        TableColumn<PayrollResultData, String> riceCol = new TableColumn<>("Rice Subsidy");
        riceCol.setPrefWidth(100);
        riceCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().riceSubsidy)));
        riceCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> phoneCol = new TableColumn<>("Phone Allow.");
        phoneCol.setPrefWidth(100);
        phoneCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().phoneAllowance)));
        phoneCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> clothingCol = new TableColumn<>("Clothing Allow.");
        clothingCol.setPrefWidth(110);
        clothingCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().clothingAllowance)));
        clothingCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> totalBenefitsCol = new TableColumn<>("Total Benefits");
        totalBenefitsCol.setPrefWidth(110);
        totalBenefitsCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().totalBenefits)));
        totalBenefitsCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-text-fill: #059669;");
        
        // Deductions Section
        TableColumn<PayrollResultData, String> sssCol = new TableColumn<>("SSS");
        sssCol.setPrefWidth(90);
        sssCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().sssDeduction)));
        sssCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> philCol = new TableColumn<>("PhilHealth");
        philCol.setPrefWidth(90);
        philCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().philhealthDeduction)));
        philCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> pagibigCol = new TableColumn<>("Pag-IBIG");
        pagibigCol.setPrefWidth(90);
        pagibigCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().pagibigDeduction)));
        pagibigCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> taxCol = new TableColumn<>("Withholding Tax");
        taxCol.setPrefWidth(120);
        taxCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().taxDeduction)));
        taxCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> deductCol = new TableColumn<>("Total Deductions");
        deductCol.setPrefWidth(130);
        deductCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().totalDeductions)));
        deductCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-text-fill: #dc2626;");
        
        // Net Pay
        TableColumn<PayrollResultData, String> netCol = new TableColumn<>("Net Pay");
        netCol.setPrefWidth(120);
        netCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().netIncome)));
        netCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1e40af;");
        
        // Metadata
        TableColumn<PayrollResultData, String> statusCol = new TableColumn<>("Status");
        statusCol.setPrefWidth(80);
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().status));
        statusCol.setCellFactory(col -> new javafx.scene.control.TableCell<PayrollResultData, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    if ("Saved".equals(status)) {
                        setStyle("-fx-text-fill: #22c55e; -fx-font-weight: bold; -fx-alignment: CENTER;");
                    } else {
                        setStyle("-fx-text-fill: #f59e0b; -fx-alignment: CENTER;");
                    }
                }
            }
        });
        
        TableColumn<PayrollResultData, String> generatedByCol = new TableColumn<>("Generated By");
        generatedByCol.setPrefWidth(120);
        generatedByCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().generatedBy));
        generatedByCol.setStyle("-fx-alignment: CENTER;");
        
        payrollTable.getColumns().addAll(payslipCol, empIdCol, nameCol, basicSalaryCol, dailyRateCol, 
            daysCol, otCol, grossCol, riceCol, phoneCol, clothingCol, totalBenefitsCol,
            sssCol, philCol, pagibigCol, taxCol, deductCol, netCol, statusCol, generatedByCol);
        
        VBox emptyState = new VBox(12);
        emptyState.setAlignment(Pos.CENTER);
        emptyState.setPadding(new Insets(40));
        ImageView emptyIcon = AppIcons.MONEY.toImageView(48);
        Label emptyText = new Label("No payroll data generated");
        emptyText.setFont(Font.font("Segoe UI", 14));
        emptyText.setTextFill(Color.web("#64748b"));
        Label emptyHint = new Label("Select a payroll period and click 'Generate Payroll' to calculate employee salaries with actual attendance data");
        emptyHint.setFont(Font.font("Segoe UI", 12));
        emptyHint.setTextFill(Color.web("#94a3b8"));
        emptyState.getChildren().addAll(emptyIcon, emptyText, emptyHint);
        payrollTable.setPlaceholder(emptyState);
        
        java.util.List<PayrollResultData> payrollResults = new java.util.ArrayList<>();
        
        // Generate Payroll Button Handler - Using Hopya's bulk generation logic
        generateBtn.setOnAction(e -> {
            LocalDate startDate = startDatePicker.getValue();
            LocalDate endDate = endDatePicker.getValue();
            
            if (startDate == null || endDate == null) {
                d.showAlert("Validation Error", "Please select both start and end dates.");
                return;
            }
            
            if (endDate.isBefore(startDate)) {
                d.showAlert("Validation Error", "End date cannot be before start date.");
                return;
            }
            
            payrollTable.getItems().clear();
            payrollResults.clear();
            generateBtn.setDisable(true);
            
            try {
                java.util.List<java.util.Map<String, Object>> employeeData =
                    payrollDAO.getEmployeeDataForPayroll(startDate, endDate);
                
                double totalGross = 0.0;
                double totalDeduct = 0.0;
                double totalNet = 0.0;
                
                for (java.util.Map<String, Object> emp : employeeData) {
                    // Use exact same field names as Hopya's getEmployeeDataForPayroll
                    String empId = emp.get("emp_id").toString();
                    String employeeName = emp.get("employee_name") != null ? emp.get("employee_name").toString() : "";
                    double basicPay = ((Number) emp.getOrDefault("basic_salary", 0.0)).doubleValue();
                    double riceSubsidy = ((Number) emp.getOrDefault("rice_subsidy", 0.0)).doubleValue();
                    double phoneAllowance = ((Number) emp.getOrDefault("phone_allowance", 0.0)).doubleValue();
                    double clothingAllowance = ((Number) emp.getOrDefault("clothing_allowance", 0.0)).doubleValue();
                    
                    // Generate payslip number (format: day-startDate)
                    String payslipNo = String.format("%d-%s", endDate.getDayOfMonth(), startDate.toString());
                    
                    // Get actual attendance data (from Hopya implementation)
                    int actualDaysWorked = d.attendanceDAO.getActualDaysWorked(empId, startDate, endDate);
                    double overtimeHours = d.attendanceDAO.getActualOvertimeHours(empId, startDate, endDate);
                    int lateMinutes = d.attendanceDAO.getActualLateMinutes(empId, startDate, endDate);
                    
                    // Calculate payroll using Hopya's formulas
                    double dailyRate = basicPay / 30;
                    double basicIncome = actualDaysWorked * dailyRate;
                    double overtimeIncome = d.payrollService.calculateOvertimePay(basicPay, overtimeHours);
                    double holidayPay = d.payrollService.calculateHolidayPay(empId, startDate, endDate, dailyRate);
                    
                    double totalBenefits = 0.0;
                    double grossIncome = 0.0;
                    double sssDeduction = 0.0;
                    double philhealthDeduction = 0.0;
                    double pagibigDeduction = 0.0;
                    double lateDeduction = 0.0;
                    double taxDeduction = 0.0;
                    double totalDeductions = 0.0;
                    double netIncome = 0.0;
                    
                    if (actualDaysWorked > 0) {
                        totalBenefits = riceSubsidy + phoneAllowance + clothingAllowance;
                        grossIncome = basicIncome + overtimeIncome + holidayPay + totalBenefits;

                        sssDeduction = d.payrollService.calculateSSSDeduction(basicPay);
                        philhealthDeduction = d.payrollService.calculatePhilHealthDeduction(basicPay);
                        pagibigDeduction = d.payrollService.calculatePagIbigDeduction(basicPay);
                        lateDeduction = d.payrollService.calculateLateDeduction(basicPay, lateMinutes);

                        double taxableIncome = grossIncome - sssDeduction - philhealthDeduction - pagibigDeduction;
                        taxDeduction = d.payrollService.calculateTaxDeduction(taxableIncome);
                        
                        totalDeductions = sssDeduction + philhealthDeduction + pagibigDeduction + taxDeduction + lateDeduction;
                        netIncome = grossIncome - totalDeductions;
                    }
                    
                    PayrollResultData result = new PayrollResultData(
                        empId, employeeName, payslipNo, basicPay, dailyRate, actualDaysWorked,
                        overtimeHours, grossIncome, riceSubsidy, phoneAllowance, clothingAllowance, totalBenefits,
                        sssDeduction, philhealthDeduction, pagibigDeduction, taxDeduction, 
                        totalDeductions, netIncome, "Preview", d.currentUser.getFullName()
                    );
                    
                    payrollResults.add(result);
                    payrollTable.getItems().add(result);
                    
                    totalGross += grossIncome;
                    totalDeduct += totalDeductions;
                    totalNet += netIncome;
                }
                
                // Update summary cards - fix structure mismatch
                VBox totalEmployeesContent = (VBox) totalEmployeesCard.getChildren().get(0);
                VBox grossPayrollContent = (VBox) grossPayrollCard.getChildren().get(0);
                VBox totalDeductionsContent = (VBox) totalDeductionsCard.getChildren().get(0);
                VBox netPayrollContent = (VBox) netPayrollCard.getChildren().get(0);
                
                ((Label) totalEmployeesContent.getChildren().get(1)).setText(String.valueOf(employeeData.size()));
                ((Label) grossPayrollContent.getChildren().get(1)).setText(String.format("₱%,.2f", totalGross));
                ((Label) totalDeductionsContent.getChildren().get(1)).setText(String.format("₱%,.2f", totalDeduct));
                ((Label) netPayrollContent.getChildren().get(1)).setText(String.format("₱%,.2f", totalNet));
                
                saveBtn.setDisable(false);
                generateBtn.setDisable(false);
                
                d.showAlert("Success", String.format("Payroll preview generated!%n%nEmployees: %d%nGross: ₱%,.2f%nDeductions: ₱%,.2f%nNet: ₱%,.2f%n%nReview and click 'Save to Database' to commit.", 
                    employeeData.size(), totalGross, totalDeduct, totalNet));
                
            } catch (Exception ex) {
                d.showAlert("Error", "Failed to generate payroll: " + ex.getMessage());
                log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                generateBtn.setDisable(false);
            }
        });
        
        // Save to Database Button Handler - Using Hopya's save logic
        saveBtn.setOnAction(e -> {
            if (payrollResults.isEmpty()) {
                d.showAlert("No Data", "Please generate payroll first before saving.");
                return;
            }
            
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirm Save");
            confirmAlert.setHeaderText("Save Payroll to Database");
            confirmAlert.setContentText("Save " + payrollResults.size() + " payroll records to database?");
            
            java.util.Optional<ButtonType> result = confirmAlert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                try {
                    LocalDate startDate = startDatePicker.getValue();
                    LocalDate endDate = endDatePicker.getValue();

                    // Convert UI objects to neutral map format for the service layer
                    java.util.List<java.util.Map<String, Object>> records = new java.util.ArrayList<>();
                    for (PayrollResultData pr : payrollResults) {
                        java.util.Map<String, Object> m = new java.util.HashMap<>();
                        m.put("employeeId",        pr.employeeId);
                        m.put("employeeName",      pr.employeeName);
                        m.put("payslipNo",         pr.payslipNo);
                        m.put("basicPay",          pr.basicPay);
                        m.put("dailyRate",         pr.dailyRate);
                        m.put("daysWorked",        pr.daysWorked);
                        m.put("overtimeHours",     pr.overtimeHours);
                        m.put("grossIncome",       pr.grossIncome);
                        m.put("riceSubsidy",       pr.riceSubsidy);
                        m.put("phoneAllowance",    pr.phoneAllowance);
                        m.put("clothingAllowance", pr.clothingAllowance);
                        m.put("totalBenefits",     pr.totalBenefits);
                        m.put("sssDeduction",      pr.sssDeduction);
                        m.put("philhealthDeduction", pr.philhealthDeduction);
                        m.put("pagibigDeduction",  pr.pagibigDeduction);
                        m.put("taxDeduction",      pr.taxDeduction);
                        m.put("totalDeductions",   pr.totalDeductions);
                        m.put("netIncome",         pr.netIncome);
                        m.put("generatedBy",       pr.generatedBy);
                        records.add(m);
                    }

                    boolean saved = com.motorph.payroll.service.DashboardDataService
                        .savePayrollTransactions(startDate, endDate, records);

                    if (saved) {
                        for (PayrollResultData pr : payrollResults) pr.status = "Saved";
                        payrollTable.refresh();
                        saveBtn.setDisable(true);
                        d.showAlert("✅ Success!", "Payroll saved successfully!\n\n" +
                            payrollResults.size() + " employee records saved to database.");
                    } else {
                        d.showAlert("Error", "Failed to save payroll. Please try again.");
                    }
                } catch (Exception ex) {
                    d.showAlert("Error", "Failed to save payroll: " + ex.getMessage());
                    log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
        });
        
        layout.getChildren().addAll(header, periodBox, summaryBox, payrollTable);
        return layout;
    }

    VBox createFinancialReportsView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #f5f7fa;");

        HBox headerRow = d.createStandardHeader(
            "Back to Dashboard", "Payroll Management — Monthly Summary Report", "#8b5cf6");
        ((Button) headerRow.getChildren().get(0))
            .setOnAction(e -> d.navigateInCurrentTab(d.createFinanceDepartmentDashboard()));

        // Year + Month selectors (mirrors Hopya GridPane layout)
        Label lblYear = new Label("Year:"); lblYear.setStyle("-fx-font-weight:bold;");
        Label lblMonth= new Label("Month:"); lblMonth.setStyle("-fx-font-weight:bold;");
        ComboBox<Integer> yearBox = new ComboBox<>();
        for (int y = 2020; y <= 2030; y++) yearBox.getItems().add(y);
        yearBox.setValue(LocalDate.now().getYear()); yearBox.setPrefWidth(150);
        ComboBox<String> monthBox = new ComboBox<>();
        String[] moNames = {"January","February","March","April","May","June",
                            "July","August","September","October","November","December"};
        monthBox.getItems().addAll(moNames);
        monthBox.setValue(moNames[LocalDate.now().getMonthValue()-1]); monthBox.setPrefWidth(150);
        
        // Department filter - only show to HR/Finance users
        Label lblDept = new Label("Department:"); lblDept.setStyle("-fx-font-weight:bold;");
        ComboBox<String> deptBox = new ComboBox<>();
        deptBox.getItems().add("All Departments");
        try {
            java.util.List<String> depts = com.motorph.payroll.service.DashboardDataService.getDepartmentNames();
            if (depts != null) deptBox.getItems().addAll(depts);
        } catch (Exception ex) { log.error("[BaseDashboard] " + ex.getMessage()); }
        deptBox.setValue("All Departments"); deptBox.setPrefWidth(180);
        
        // Hide department filter for regular employees (context-based reporting)
        if (!d.currentUser.canViewAllReports() && !d.currentUser.canAccessHRFeatures() && !d.currentUser.canAccessFinanceFeatures()) {
            lblDept.setVisible(false);
            deptBox.setVisible(false);
        }
        
        Button generateBtn = new Button("Generate Report");
        generateBtn.setStyle("-fx-background-color:#e74c3c;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:10 20;-fx-background-radius:4;");
        javafx.scene.layout.GridPane periodGrid = new javafx.scene.layout.GridPane();
        periodGrid.setHgap(20); periodGrid.setVgap(15);
        periodGrid.add(lblYear,0,0); periodGrid.add(yearBox,1,0);
        periodGrid.add(lblMonth,2,0); periodGrid.add(monthBox,3,0);
        periodGrid.add(lblDept,0,1); periodGrid.add(deptBox,1,1);
        periodGrid.add(generateBtn,3,2);


        // Table with nested / grouped column headers
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-font-size:12px; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent; -fx-focused-mark-color: transparent; -fx-focus-traversable: false;");
        table.setMinHeight(300);

        // Plain leaf columns (idx 0-4)
        TableColumn<String[],String> cEmpNo = d.mkRptCol("Employee No",0,95);
        TableColumn<String[],String> cName  = d.mkRptCol("Employee Full Name",1,195);
        TableColumn<String[],String> cPos   = d.mkRptCol("Position",2,155);
        TableColumn<String[],String> cDept  = d.mkRptCol("Department",3,130);
        TableColumn<String[],String> cGross = d.mkRptCol("Gross Income",4,130);

        // SOCIAL SECURITY SYSTEM group (idx 5,6)
        TableColumn<String[],String> gSSS = new TableColumn<>("SOCIAL SECURITY SYSTEM");
        gSSS.getColumns().addAll(d.mkRptCol("Social Security No.",5,150), d.mkRptCol("Social Security Contribution",6,180));

        // PHILHEALTH group (idx 7,8)
        TableColumn<String[],String> gPH = new TableColumn<>("PHILHEALTH");
        gPH.getColumns().addAll(d.mkRptCol("Philhealth No.",7,145), d.mkRptCol("Philhealth Contribution",8,165));

        // PAG-IBIG group (idx 9,10)
        TableColumn<String[],String> gPI = new TableColumn<>("PAG-IBIG");
        gPI.getColumns().addAll(d.mkRptCol("Pag-ibig No.",9,135), d.mkRptCol("Pag-Ibig Contribution",10,155));

        // BIR group (idx 11,12)
        TableColumn<String[],String> gBIR = new TableColumn<>("BIR");
        gBIR.getColumns().addAll(d.mkRptCol("TIN",11,140), d.mkRptCol("Withholding Tax",12,145));

        TableColumn<String[],String> cNet = d.mkRptCol("Net Pay",13,130);
        table.getColumns().addAll(cEmpNo,cName,cPos,cDept,cGross,gSSS,gPH,gPI,gBIR,cNet);

        javafx.collections.ObservableList<String[]> tableData =
            javafx.collections.FXCollections.observableArrayList();
        table.setItems(tableData);

        // Remove inner ScrollPane to avoid double scrollbars - d.navigateInCurrentTab() already wraps content
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox reportSection = new VBox(5);
        reportSection.setStyle("-fx-background-color:white;-fx-border-color:#d1d5db;-fx-border-width:1;-fx-border-radius:4;-fx-padding:12;");
        Label rptLbl = new Label("Payroll Summary Report");
        rptLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        rptLbl.setPadding(new Insets(0,0,8,0));
        reportSection.getChildren().addAll(rptLbl, table);
        VBox.setVgrow(reportSection, Priority.ALWAYS);

        generateBtn.setOnAction(e -> {
            Integer yr = yearBox.getValue(); String mo = monthBox.getValue();
            String dept = deptBox.getValue();
            if (yr == null || mo == null) { d.showAlert("Validation","Select year and month."); return; }
            int month = java.time.Month.valueOf(mo.toUpperCase()).getValue();
            java.time.YearMonth ym = java.time.YearMonth.of(yr, month);
            LocalDate s = ym.atDay(1), en = ym.atEndOfMonth();
            
            // Context-based reporting: employees see only their data, HR/Finance see aggregated
            final String empIdFilter;
            final String finalDept;
            if (!d.currentUser.canViewAllReports() && !d.currentUser.canAccessHRFeatures() && !d.currentUser.canAccessFinanceFeatures()) {
                empIdFilter = d.currentUser.getEmployeeId();
                finalDept = null;
            } else {
                empIdFilter = null;
                finalDept = dept;
            }
            
            tableData.clear(); generateBtn.setDisable(true);
            new Thread(() -> {
                java.util.List<String[]> rows =
                    com.motorph.payroll.service.DashboardDataService.getPayrollSummaryReport(s, en, finalDept, empIdFilter);
                final int count = rows.size();
                Platform.runLater(() -> {
                    tableData.addAll(rows);
                    generateBtn.setDisable(false);
                    if (count == 0)
                        d.showAlert("No Data", "No payroll records found for " + mo + " " + yr +
                            (finalDept != null && !finalDept.equals("All Departments") ? " in " + finalDept : "") +
                            ".\n\nGenerate and save payroll first from Payroll Processing.");
                });
            }, "payroll-summary-report-loader").start();
        });

        Button exportPdfBtn2 = new Button("\u2b07  Export PDF");
        exportPdfBtn2.setStyle("-fx-background-color:#dc2626;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:6;");
        exportPdfBtn2.setOnAction(e -> {
            if (tableData.isEmpty()) { d.showAlert("No Data","Generate the report first."); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Save Payroll Summary PDF");
            fc.setInitialFileName("PayrollSummaryReport_" + monthBox.getValue() + "_" + yearBox.getValue() + ".pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files","*.pdf"));
            java.io.File pdfFile = fc.showSaveDialog(exportPdfBtn2.getScene().getWindow());
            if (pdfFile == null) return;

            java.util.List<java.util.Map<String, Object>> pdfRows = new java.util.ArrayList<>();
            for (String[] r : tableData) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("empId",                    r.length > 0  ? r[0]  : "");
                map.put("employeeName",             r.length > 1  ? r[1]  : "");
                map.put("position",                 r.length > 2  ? r[2]  : "");
                map.put("department",               r.length > 3  ? r[3]  : "");
                double sssContribution        = r.length > 6  ? parseDoubleSafe(r[6])  : 0.0;
                double philhealthContribution = r.length > 8  ? parseDoubleSafe(r[8])  : 0.0;
                double pagibigContribution    = r.length > 10 ? parseDoubleSafe(r[10]) : 0.0;
                double withholdingTax         = r.length > 12 ? parseDoubleSafe(r[12]) : 0.0;

                map.put("grossIncome",              r.length > 4  ? parseDoubleSafe(r[4])  : 0.0);
                map.put("sssNo",                    r.length > 5  ? r[5]  : "");
                map.put("sssContribution",          sssContribution);
                map.put("philhealthNo",             r.length > 7  ? r[7]  : "");
                map.put("philhealthContribution",   philhealthContribution);
                map.put("pagibigNo",                r.length > 9  ? r[9]  : "");
                map.put("pagibigContribution",      pagibigContribution);
                map.put("tin",                      r.length > 11 ? r[11] : "");
                map.put("withholdingTax",           withholdingTax);
                map.put("netPay",                   r.length > 13 ? parseDoubleSafe(r[13]) : 0.0);
                // Total deductions is the sum of the same four statutory components above —
                // computed once here and reused, instead of re-parsing the same currency
                // strings a second time for this field (the duplication a Week 8 reporting
                // review flagged: the same four values were being parsed twice).
                map.put("totalDeductions",          r.length > 13
                    ? sssContribution + philhealthContribution + pagibigContribution + withholdingTax
                    : 0.0);
                pdfRows.add(map);
            }
            String period = monthBox.getValue() + " " + yearBox.getValue();
            String selectedDeptForPdf = deptBox.getValue() != null ? deptBox.getValue() : "All Departments";
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generatePayrollSummaryPdf(pdfRows, period, selectedDeptForPdf, d.currentUser.getFullName(), pdfFile)) {
                d.showAlert("PDF Exported","Payroll summary report saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                d.showAlert("Export Failed","Could not generate the payroll summary PDF.");
            }
        });

        Button exportBtn = new Button("Export CSV");
        exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:5;");
        exportBtn.setOnAction(e -> {
            if (tableData.isEmpty()) { d.showAlert("No Data","Generate the report first."); return; }
            java.io.File csvFile = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                exportBtn.getScene().getWindow(), "Save Payroll Summary CSV",
                "PayrollSummaryReport_" + monthBox.getValue() + "_" + yearBox.getValue() + ".csv");
            if (csvFile == null) return;
            try {
                StringBuilder csv = new StringBuilder();
                csv.append("Employee No,Employee Name,Position,Department,Gross Income,SSS No,SSS Contribution,PhilHealth No,PhilHealth Contribution,Pag-IBIG No,Pag-IBIG Contribution,TIN,Withholding Tax,Net Pay\n");
                for (String[] r : tableData) {
                    for (int i = 0; i < r.length; i++) {
                        String cell = r[i];
                        // Fix scientific notation for ID fields (indices 5, 7, 9, 11)
                        if ((i == 5 || i == 7 || i == 9 || i == 11) && cell != null && !cell.isEmpty()) {
                            try {
                                // If it's a number, format it as a string to prevent scientific notation
                                double num = Double.parseDouble(cell);
                                if (num > 0 && (cell.contains("E") || cell.contains("e") || num > 1e9)) {
                                    cell = String.format("%.0f", num);
                                }
                            } catch (NumberFormatException ex) { log.error("[BaseDashboard] " + ex.getMessage()); }
                        }
                        // Remove peso symbol for CSV compatibility
                        if (cell != null) {
                            cell = cell.replace("\u20b1", "");
                        }
                        if (cell.contains(",") || cell.contains("\"") || cell.contains("\n"))
                            cell = "\"" + cell.replace("\"", "\"\"") + "\"";
                        csv.append(cell);
                        if (i < r.length - 1) csv.append(",");
                    }
                    csv.append("\n");
                }
                com.motorph.payroll.util.CsvExportService.writeCsvContent(csvFile, csv.toString());
                d.showAlert("CSV Exported","Payroll summary report saved to:\n" + csvFile.getAbsolutePath());
            } catch (java.nio.file.FileSystemException ex) {
                d.showAlert("Export Failed","File is in use by another program.\nPlease close the file (e.g., Excel) and try again.");
            } catch (Exception ex) {
                d.showAlert("Export Failed","Could not generate the payroll summary CSV: " + ex.getMessage());
            }
        });

        HBox bottomBar = new HBox(12, exportBtn, exportPdfBtn2);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        bottomBar.setPadding(new Insets(8,0,0,0));

        layout.getChildren().addAll(headerRow, periodGrid, reportSection, bottomBar);
        return layout;
    }

    VBox createAttendanceTimecardView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #f5f7fa;");

        HBox headerRow = d.createStandardHeader(
            "Back to Dashboard", "Attendance — Employee Timecard", "#f59e0b");
        ((Button) headerRow.getChildren().get(0))
            .setOnAction(e -> d.navigateInCurrentTab(d.createFinanceDepartmentDashboard()));

        // Employee and date selection
        Label lblEmp = new Label("Employee ID:"); lblEmp.setStyle("-fx-font-weight:bold;");
        TextField empField = new TextField(); empField.setPrefWidth(120);
        empField.setPromptText("Enter Employee ID");
        
        Label lblStart = new Label("Start Date:"); lblStart.setStyle("-fx-font-weight:bold;");
        DatePicker startDate = new DatePicker(); startDate.setPrefWidth(150);
        startDate.setValue(LocalDate.now().withDayOfMonth(1));
        
        Label lblEnd = new Label("End Date:"); lblEnd.setStyle("-fx-font-weight:bold;");
        DatePicker endDate = new DatePicker(); endDate.setPrefWidth(150);
        endDate.setValue(LocalDate.now());
        
        Button generateBtn = new Button("Generate Timecard");
        generateBtn.setStyle("-fx-background-color:#f59e0b;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:10 20;-fx-background-radius:4;");
        
        javafx.scene.layout.GridPane filterGrid = new javafx.scene.layout.GridPane();
        filterGrid.setHgap(20); filterGrid.setVgap(15);
        filterGrid.add(lblEmp,0,0); filterGrid.add(empField,1,0);
        filterGrid.add(lblStart,2,0); filterGrid.add(startDate,3,0);
        filterGrid.add(lblEnd,4,0); filterGrid.add(endDate,5,0);
        filterGrid.add(generateBtn,5,1);

        // Table for preview
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-font-size:11px; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5;");
        table.setMinHeight(300);

        TableColumn<String[],String> cDate = d.mkRptCol("Date",5,80);
        TableColumn<String[],String> cDay = d.mkRptCol("Day",6,70);
        TableColumn<String[],String> cTimeIn = d.mkRptCol("Time In",7,70);
        TableColumn<String[],String> cBreakOut = d.mkRptCol("Break Out",8,70);
        TableColumn<String[],String> cBreakIn = d.mkRptCol("Break In",9,70);
        TableColumn<String[],String> cTimeOut = d.mkRptCol("Time Out",10,70);
        TableColumn<String[],String> cTotalHrs = d.mkRptCol("Total Hours",11,80);
        TableColumn<String[],String> cRemarks = d.mkRptCol("Remarks",12,70);
        table.getColumns().addAll(cDate,cDay,cTimeIn,cBreakOut,cBreakIn,cTimeOut,cTotalHrs,cRemarks);

        javafx.collections.ObservableList<String[]> tableData =
            javafx.collections.FXCollections.observableArrayList();
        table.setItems(tableData);

        VBox reportSection = new VBox(5);
        reportSection.setStyle("-fx-background-color:white;-fx-border-color:#d1d5db;-fx-border-width:1;-fx-border-radius:4;-fx-padding:12;");
        Label rptLbl = new Label("Attendance Timecard Preview");
        rptLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        rptLbl.setPadding(new Insets(0,0,8,0));
        reportSection.getChildren().addAll(rptLbl, table);
        VBox.setVgrow(reportSection, Priority.ALWAYS);

        generateBtn.setOnAction(e -> {
            String empId = empField.getText().trim();
            LocalDate s = startDate.getValue();
            LocalDate en = endDate.getValue();
            if (empId.isEmpty() || s == null || en == null) {
                d.showAlert("Validation","Enter Employee ID and select date range.");
                return;
            }
            tableData.clear(); generateBtn.setDisable(true);
            new Thread(() -> {
                java.util.List<String[]> rows =
                    com.motorph.payroll.service.DashboardDataService.getEmployeeTimecard(empId, s, en);
                final int count = rows.size();
                Platform.runLater(() -> {
                    tableData.addAll(rows);
                    generateBtn.setDisable(false);
                    if (count == 0)
                        d.showAlert("No Data", "No attendance records found for employee " + empId +
                            " from " + s + " to " + en + ".");
                });
            }, "attendance-timecard-loader").start();
        });

        // Clear button to reset form
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#64748b;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:6;");
        clearBtn.setOnAction(e -> {
            empField.clear();
            startDate.setValue(LocalDate.now().withDayOfMonth(1));
            endDate.setValue(LocalDate.now());
            tableData.clear();
        });

        Button exportPdfBtn = new Button("\u2b07  Export PDF");
        exportPdfBtn.setStyle("-fx-background-color:#dc2626;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:6;");
        exportPdfBtn.setOnAction(e -> {
            if (tableData.isEmpty()) { d.showAlert("No Data","Generate the timecard first."); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Save Attendance Timecard");
            fc.setInitialFileName("AttendanceTimecard_" + empField.getText().trim() + ".pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files","*.pdf"));
            java.io.File pdfFile = fc.showSaveDialog(exportPdfBtn.getScene().getWindow());
            if (pdfFile == null) return;

            java.util.List<java.util.Map<String, Object>> pdfRows = new java.util.ArrayList<>();
            for (String[] r : tableData) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("empId", r.length > 0 ? r[0] : "");
                map.put("employeeName", r.length > 1 ? r[1] : "");
                map.put("position", r.length > 2 ? r[2] : "");
                map.put("department", r.length > 3 ? r[3] : "");
                map.put("periodEndDate", r.length > 4 ? r[4] : "");
                map.put("date", r.length > 5 ? r[5] : "");
                map.put("day", r.length > 6 ? r[6] : "");
                map.put("timeIn", r.length > 7 ? r[7] : "");
                map.put("breakOut", r.length > 8 ? r[8] : "");
                map.put("breakIn", r.length > 9 ? r[9] : "");
                map.put("timeOut", r.length > 10 ? r[10] : "");
                map.put("totalHours", r.length > 11 ? r[11] : "");
                map.put("remarks", r.length > 12 ? r[12] : "");
                pdfRows.add(map);
            }
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generateAttendanceTimecardPdf(pdfRows, d.currentUser.getFullName(), pdfFile)) {
                d.showAlert("PDF Exported","Attendance timecard saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                d.showAlert("Export Failed","Could not generate the attendance timecard PDF.");
            }
        });

        HBox bottomBar = new HBox(12, clearBtn, exportPdfBtn);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        bottomBar.setPadding(new Insets(8,0,0,0));

        layout.getChildren().addAll(headerRow, filterGrid, reportSection, bottomBar);
        return layout;
    }

    VBox createPayrollAdjustmentsView() {
        com.motorph.payroll.service.DashboardDataService.ensurePayslipGeneratedByColumn();

        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(28, 36, 28, 36));
        mainContainer.setStyle("-fx-background-color: #f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Payroll Adjustments", "#22c55e");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> d.navigateInCurrentTab(d.createFinanceDepartmentDashboard()));
        
        VBox filterPanel = new VBox(15);
        filterPanel.setPadding(new Insets(20));
        filterPanel.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);");
        
        Label filterTitle = new Label("Search & Filter Payroll Records");
        filterTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 16));
        
        HBox filterRow1 = new HBox(15);
        filterRow1.setAlignment(Pos.CENTER_LEFT);
        
        Label scopeLabel = new Label("Scope:");
        scopeLabel.setMinWidth(80);
        ComboBox<String> scopeCombo = new ComboBox<>();
        scopeCombo.getItems().addAll("Company-Wide", "By Department", "By Employee");
        scopeCombo.setValue("Company-Wide");
        scopeCombo.setPrefWidth(180);
        
        Label deptLabel = new Label("Department:");
        deptLabel.setMinWidth(80);
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.setPrefWidth(200);
        deptCombo.setDisable(true);
        
        Label empLabel = new Label("Employee ID:");
        empLabel.setMinWidth(90);
        TextField empIdField = new TextField();
        empIdField.setPromptText("Enter Employee ID");
        empIdField.setPrefWidth(150);
        empIdField.setDisable(true);
        
        filterRow1.getChildren().addAll(scopeLabel, scopeCombo, deptLabel, deptCombo, empLabel, empIdField);
        
        HBox filterRow2 = new HBox(15);
        filterRow2.setAlignment(Pos.CENTER_LEFT);
        
        Label periodLabel = new Label("Period:");
        periodLabel.setMinWidth(80);
        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Start Date");
        startDatePicker.setPrefWidth(150);
        
        Label toLabel = new Label("to");
        DatePicker endDatePicker = new DatePicker();
        endDatePicker.setPromptText("End Date");
        endDatePicker.setPrefWidth(150);
        
        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20;");
        
        Button refreshBtn = new Button("Refresh");
        refreshBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 8 20;");
        
        filterRow2.getChildren().addAll(periodLabel, startDatePicker, toLabel, endDatePicker, searchBtn, refreshBtn);
        
        filterPanel.getChildren().addAll(filterTitle, filterRow1, filterRow2);
        
        scopeCombo.setOnAction(e -> {
            String scope = scopeCombo.getValue();
            deptCombo.setDisable(!"By Department".equals(scope));
            empIdField.setDisable(!"By Employee".equals(scope));
        });
        
        TableView<PayrollAdjustmentRecord> payrollTable = new TableView<>();
        payrollTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        payrollTable.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #e2e8f0; -fx-border-width: 1;" +
            "-fx-background-radius: 8; -fx-border-radius: 8;");
        payrollTable.setFixedCellSize(40);
        
        TableColumn<PayrollAdjustmentRecord, String> payslipNoCol = new TableColumn<>("Payslip No");
        payslipNoCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("payslipNo"));
        payslipNoCol.setMinWidth(110);
        
        TableColumn<PayrollAdjustmentRecord, String> empIdCol = new TableColumn<>("Emp ID");
        empIdCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("employeeId"));
        empIdCol.setMinWidth(70);
        empIdCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollAdjustmentRecord, String> nameCol = new TableColumn<>("Employee Name");
        nameCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("employeeName"));
        nameCol.setMinWidth(160);
        
        TableColumn<PayrollAdjustmentRecord, String> deptCol = new TableColumn<>("Department");
        deptCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("department"));
        deptCol.setMinWidth(130);
        
        TableColumn<PayrollAdjustmentRecord, String> periodCol = new TableColumn<>("Pay Period");
        periodCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("period"));
        periodCol.setMinWidth(140);
        periodCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollAdjustmentRecord, Double> grossCol = new TableColumn<>("Gross Pay");
        grossCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("grossPay"));
        grossCol.setMinWidth(110);
        grossCol.setStyle("-fx-alignment: CENTER-RIGHT;");
        grossCol.setCellFactory(col -> new TableCell<PayrollAdjustmentRecord, Double>() {
            @Override
            protected void updateItem(Double amount, boolean empty) {
                super.updateItem(amount, empty);
                setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 12 0 0;");
                setText((empty || amount == null) ? null : String.format("\u20b1 %,.2f", amount));
            }
        });
        
        TableColumn<PayrollAdjustmentRecord, Double> netCol = new TableColumn<>("Net Pay");
        netCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("netPay"));
        netCol.setMinWidth(110);
        netCol.setStyle("-fx-alignment: CENTER-RIGHT;");
        netCol.setCellFactory(col -> new TableCell<PayrollAdjustmentRecord, Double>() {
            @Override
            protected void updateItem(Double amount, boolean empty) {
                super.updateItem(amount, empty);
                setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 12 0 0; -fx-font-weight: bold; -fx-text-fill: #16a34a;");
                setText((empty || amount == null) ? null : String.format("\u20b1 %,.2f", amount));
            }
        });

        TableColumn<PayrollAdjustmentRecord, String> genByCol = new TableColumn<>("Generated By");
        genByCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("generatedBy"));
        genByCol.setMinWidth(120);
        genByCol.setStyle("-fx-alignment: CENTER;");

        payrollTable.getColumns().addAll(payslipNoCol, empIdCol, nameCol, deptCol, periodCol, grossCol, netCol, genByCol);
        
        deptCombo.getItems().addAll(
            com.motorph.payroll.service.DashboardDataService.getDepartmentsFromDepartmentTable());
        
        javafx.collections.ObservableList<PayrollAdjustmentRecord> payrollData = javafx.collections.FXCollections.observableArrayList();
        payrollTable.setItems(payrollData);
        
        searchBtn.setOnAction(e -> {
            payrollData.clear();
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService.searchPayslips(
                scopeCombo.getValue(),
                deptCombo.getValue(),
                empIdField.getText().trim(),
                startDatePicker.getValue(),
                endDatePicker.getValue()
            );
            for (String[] r : rows) {
                String period = (r[4] != null ? r[4] : "") + " to " + (r[5] != null ? r[5] : "");
                double gross = 0, net = 0;
                try { gross = Double.parseDouble(r[6]); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); }
                try { net   = Double.parseDouble(r[7]); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); }
                payrollData.add(new PayrollAdjustmentRecord(r[0], r[1], r[2], r[3], period, gross, net, r[8]));
            }
        });
        
        refreshBtn.setOnAction(e -> {
            scopeCombo.setValue("Company-Wide");
            deptCombo.setValue(null);
            empIdField.clear();
            startDatePicker.setValue(null);
            endDatePicker.setValue(null);
            payrollData.clear();
        });
        
        HBox buttonBar = new HBox(15);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(10, 0, 0, 0));
        
        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setStyle(
            "-fx-background-color: #d97706;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;");
        deleteBtn.setOnMouseEntered(e2 -> deleteBtn.setStyle(
            "-fx-background-color: #b45309;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        deleteBtn.setOnMouseExited(e2 -> deleteBtn.setStyle(
            "-fx-background-color: #d97706;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        deleteBtn.setOnAction(e -> {
            PayrollAdjustmentRecord selected = payrollTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                d.showAlert("No Selection", "Please select a payroll record to delete.");
                return;
            }
            
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deletion");
            confirm.setHeaderText("Delete Payroll Record");
            confirm.setContentText("Are you sure you want to delete payslip " + selected.getPayslipNo() + 
                                  " for " + selected.getEmployeeName() + "?\n\nThis action cannot be undone.");
            
            if (confirm.showAndWait().get() == ButtonType.OK) {
                if (com.motorph.payroll.service.DashboardDataService.deletePayslip(selected.getPayslipNo())) {
                    payrollData.remove(selected);
                    d.showAlert("Success", "Payroll record deleted successfully.");
                } else {
                    d.showAlert("Error", "Failed to delete payroll record.");
                }
            }
        });
        
        Button batchDeleteBtn = new Button("Delete All Results");
        batchDeleteBtn.setStyle(
            "-fx-background-color: #dc2626;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;");
        batchDeleteBtn.setOnMouseEntered(e2 -> batchDeleteBtn.setStyle(
            "-fx-background-color: #b91c1c;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        batchDeleteBtn.setOnMouseExited(e2 -> batchDeleteBtn.setStyle(
            "-fx-background-color: #dc2626;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        batchDeleteBtn.setOnAction(e -> {
            if (payrollData.isEmpty()) {
                d.showAlert("No Data", "No payroll records to delete.");
                return;
            }
            
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Batch Deletion");
            confirm.setHeaderText("Delete All Displayed Records");
            confirm.setContentText("Are you sure you want to delete all " + payrollData.size() + 
                                  " payroll records currently displayed?\n\nThis action cannot be undone.");
            
            if (confirm.showAndWait().get() == ButtonType.OK) {
                java.util.List<String> nos = new java.util.ArrayList<>();
                for (PayrollAdjustmentRecord record : payrollData) nos.add(record.getPayslipNo());
                int deletedCount = com.motorph.payroll.service.DashboardDataService.batchDeletePayslips(nos);
                payrollData.clear();
                d.showAlert("Success", deletedCount + " payroll records deleted successfully.");
            }
        });
        
        buttonBar.getChildren().addAll(deleteBtn, batchDeleteBtn);
        
        VBox.setVgrow(payrollTable, Priority.ALWAYS);
        mainContainer.getChildren().addAll(header, filterPanel, buttonBar, payrollTable);
        return mainContainer;
    }

    VBox createBudgetPlanningView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color: #f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Department Budget Planning", "#d97706");
        ((Button) header.getChildren().get(0))
            .setOnAction(e -> d.navigateInCurrentTab(d.createFinanceDepartmentDashboard()));

        // ── Year filter ──────────────────────────────────────────────────────
        Label yearLbl = new Label("Year:");
        yearLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        ComboBox<Integer> yearBox = new ComboBox<>();
        for (int y = 2020; y <= 2030; y++) yearBox.getItems().add(y);
        yearBox.setValue(LocalDate.now().getYear());
        yearBox.setPrefWidth(120);
        Button loadBtn = new Button("Load Budget");
        loadBtn.setStyle("-fx-background-color:#d97706;-fx-text-fill:white;-fx-font-weight:bold;" +
                         "-fx-padding:8 18;-fx-background-radius:6;");
        HBox filterBar = new HBox(12, yearLbl, yearBox, loadBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(14));
        filterBar.setStyle("-fx-background-color:white;-fx-background-radius:8;" +
                           "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),6,0,0,2);");

        // ── Summary stat row (live labels, refreshed on load) ───────────────
        Label[] summaryVals = new Label[4];
        String[] summaryTitles  = {"TOTAL PAYROLL BUDGET","TOTAL HEADCOUNT","AVG COST PER EMPLOYEE","NET DISBURSEMENT"};
        String[] summaryColors  = {"#3b82f6","#22c55e","#d97706","#8b5cf6"};
        AppIcons[] summaryIcons = {AppIcons.MONEY, AppIcons.TEAM, AppIcons.CALCULATION, AppIcons.ANALYTICS};
        HBox statsRow = new HBox(14);
        statsRow.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 4; i++) {
            summaryVals[i] = new Label("—");
            summaryVals[i].setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
            summaryVals[i].setTextFill(Color.web(summaryColors[i]));
            HBox topRow = new HBox(8, summaryIcons[i].toImageView(22), summaryVals[i]);
            topRow.setAlignment(Pos.CENTER_LEFT);
            Label titleLbl = new Label(summaryTitles[i]);
            titleLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 10));
            titleLbl.setTextFill(Color.web("#64748b"));
            VBox card = new VBox(4, topRow, titleLbl);
            card.setPadding(new Insets(14, 18, 14, 18));
            card.setPrefWidth(220);
            card.setStyle("-fx-background-color:white;-fx-background-radius:8;" +
                          "-fx-border-color:" + summaryColors[i] + ";-fx-border-insets:0 0 0 0;" +
                          "-fx-background-insets:0 0 0 4;-fx-border-width:0 0 0 4;" +
                          "-fx-effect:dropshadow(three-pass-box,rgba(0,0,0,0.07),5,0,0,2);");
            HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
            statsRow.getChildren().add(card);
        }

        // ── Department Allocation Table ──────────────────────────────────────
        TableView<String[]> deptTable = new TableView<>();
        deptTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        deptTable.setPrefHeight(280);
        deptTable.setStyle("-fx-font-size:13px;-fx-background-color:white;" +
                           "-fx-border-color:#e2e8f0;-fx-border-radius:8;");
        deptTable.setPlaceholder(new Label("Select a year and click 'Load Budget'."));
        String[][] deptCols = {
            {"Department",        "0", "180"},
            {"Headcount",         "1",  "90"},
            {"Gross Salary (₱)",  "2", "145"},
            {"Benefits (₱)",      "3", "120"},
            {"Deductions (₱)",    "4", "130"},
            {"Net Pay (₱)",       "5", "130"},
            {"% of Total",        "6",  "90"}
        };
        for (String[] c : deptCols) {
            final int idx = Integer.parseInt(c[1]);
            TableColumn<String[], String> col = new TableColumn<>(c[0]);
            col.setCellValueFactory(p -> new javafx.beans.property.SimpleStringProperty(
                p.getValue().length > idx ? p.getValue()[idx] : ""));
            col.setPrefWidth(Double.parseDouble(c[2]));
            if (idx >= 2) {
                col.setStyle("-fx-alignment: CENTER-RIGHT;");
                col.setCellFactory(tc -> new TableCell<String[], String>() {
                    @Override protected void updateItem(String s, boolean empty) {
                        super.updateItem(s, empty);
                        if (empty || s == null) { setText(null); setStyle(""); return; }
                        setText(s);
                        setStyle("-fx-alignment: CENTER-RIGHT;");
                    }
                });
            }
            deptTable.getColumns().add(col);
        }
        Label deptTitle = new Label("Department Budget Allocation");
        deptTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        deptTitle.setTextFill(Color.web("#1e293b"));
        VBox deptPanel = new VBox(10, deptTitle, deptTable);
        deptPanel.setPadding(new Insets(18));
        deptPanel.setStyle("-fx-background-color:white;-fx-background-radius:10;" +
                           "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),8,0,0,2);");

        // ── Cost Category Breakdown ──────────────────────────────────────────
        TableView<String[]> catTable = new TableView<>();
        catTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        catTable.setPrefHeight(200);
        catTable.setStyle("-fx-font-size:13px;-fx-background-color:white;" +
                          "-fx-border-color:#e2e8f0;-fx-border-radius:8;");
        catTable.setPlaceholder(new Label("Load budget data to see breakdown."));
        String[][] catCols = {
            {"Cost Category",  "0", "220"},
            {"Amount (₱)",     "1", "160"},
            {"% of Gross",     "2", "110"}
        };
        for (String[] c : catCols) {
            final int idx = Integer.parseInt(c[1]);
            TableColumn<String[], String> col = new TableColumn<>(c[0]);
            col.setCellValueFactory(p -> new javafx.beans.property.SimpleStringProperty(
                p.getValue().length > idx ? p.getValue()[idx] : ""));
            col.setPrefWidth(Double.parseDouble(c[2]));
            catTable.getColumns().add(col);
        }
        Label catTitle = new Label("Cost Category Breakdown");
        catTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        catTitle.setTextFill(Color.web("#1e293b"));
        VBox catPanel = new VBox(10, catTitle, catTable);
        catPanel.setPadding(new Insets(18));
        catPanel.setStyle("-fx-background-color:white;-fx-background-radius:10;" +
                          "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),8,0,0,2);");

        // ── Load logic ───────────────────────────────────────────────────────
        Runnable loadData = () -> {
            int year = yearBox.getValue();
            try {
                java.util.List<String[]> deptRows = new java.util.ArrayList<>();
                double totalGross = 0, totalNet = 0, totalBenefits = 0, totalDeductions = 0;
                int    totalHeadcount = 0;
                for (String[] br : DashboardDataService.getDepartmentBudgetRows(year)) {
                    double gross      = Double.parseDouble(br[2]);
                    double benefits   = Double.parseDouble(br[3]);
                    double deductions = Double.parseDouble(br[4]);
                    double net        = Double.parseDouble(br[5]);
                    int    hc         = Integer.parseInt(br[1]);
                    totalGross      += gross;
                    totalNet        += net;
                    totalBenefits   += benefits;
                    totalDeductions += deductions;
                    totalHeadcount  += hc;
                    deptRows.add(new String[]{
                        br[0],
                        br[1],
                        String.format("%,.2f", gross),
                        String.format("%,.2f", benefits),
                        String.format("%,.2f", deductions),
                        String.format("%,.2f", net),
                        "\u2014"   // % filled below
                    });
                }

                // Fill % of total
                final double tg = totalGross;
                deptRows.forEach(r -> r[6] = tg > 0
                    ? String.format("%.1f%%", (Double.parseDouble(r[2].replace(",","")) / tg) * 100)
                    : "0%");

                // Cost category breakdown
                double finalTotalGross       = totalGross;
                double finalTotalBenefits    = totalBenefits;
                double finalTotalDeductions  = totalDeductions;

                // Salary base = gross - benefits
                double salaryBase = Math.max(0, finalTotalGross - finalTotalBenefits);
                java.util.List<String[]> catRows = java.util.List.of(
                    new String[]{"Base Salary",
                        String.format("%,.2f", salaryBase),
                        finalTotalGross > 0 ? String.format("%.1f%%", salaryBase / finalTotalGross * 100) : "0%"},
                    new String[]{"Allowances & Benefits",
                        String.format("%,.2f", finalTotalBenefits),
                        finalTotalGross > 0 ? String.format("%.1f%%", finalTotalBenefits / finalTotalGross * 100) : "0%"},
                    new String[]{"Statutory Deductions (SSS / PhilHealth / Pag-IBIG / Tax)",
                        String.format("%,.2f", finalTotalDeductions),
                        finalTotalGross > 0 ? String.format("%.1f%%", finalTotalDeductions / finalTotalGross * 100) : "0%"}
                );

                // Update UI on JavaFX thread
                final double fGross = totalGross, fNet = totalNet;
                final int    fHC    = totalHeadcount;
                javafx.application.Platform.runLater(() -> {
                    summaryVals[0].setText(fGross > 0 ? "₱" + d.fmtCompact(fGross) : "—");
                    summaryVals[1].setText(String.valueOf(fHC));
                    summaryVals[2].setText(fHC > 0 ? "₱" + d.fmtCompact(fGross / fHC) : "—");
                    summaryVals[3].setText(fNet  > 0 ? "₱" + d.fmtCompact(fNet)  : "—");
                    deptTable.getItems().setAll(deptRows);
                    catTable.getItems().setAll(catRows);
                });

            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                    d.showAlert("Error", "Could not load budget data: " + ex.getMessage()));
            }
        };

        loadBtn.setOnAction(e -> new Thread(loadData, "budget-load").start());

        // Auto-load current year on open
        javafx.application.Platform.runLater(() -> new Thread(loadData, "budget-load-init").start());

        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: #f8fafc;");

        layout.getChildren().addAll(header, filterBar, statsRow, deptPanel, catPanel);

        VBox wrapper = new VBox(scroll);
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);
        return wrapper;
    }

    VBox createPayrollApprovalView() {
        if (!d.currentUser.isSupervisor()) {
            VBox denied = new VBox(new Label("Access denied. This view requires Finance supervisor access."));
            denied.setAlignment(Pos.CENTER);
            denied.setPadding(new Insets(40));
            return denied;
        }
        DashboardDataService.ensurePayslipApprovalColumns();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Payroll Approval — Review and Authorise Disbursements", "#3b82f6");
        ((Button) header.getChildren().get(0)).setOnAction(e -> d.navigateBackToDashboard());

        Label sub = new Label("Processed payslips require supervisor authorisation before disbursement.");
        sub.setFont(Font.font("Segoe UI", 13));
        sub.setTextFill(Color.web("#64748b"));

        TableView<String[]> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setStyle("-fx-focus-color:transparent; -fx-faint-focus-color:transparent; -fx-border-color:#e2e8f0; -fx-border-radius:6;");
        tbl.setPrefHeight(420);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        Object[][] colDefs = {
            {"Payslip No",   0, 130},
            {"Employee",     1, 155},
            {"Department",   3, 120},
            {"Period",       4,  95},
            {"Gross (PHP)",  5,  95},
            {"Net Pay (PHP)",6,  95},
            {"Generated By", 7,  120},
            {"Status",       8,   80}
        };
        for (Object[] cd : colDefs) {
            String label = (String) cd[0];
            int idx = (int) cd[1];
            TableColumn<String[], String> col = new TableColumn<>(label);
            col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().length > idx ? d.getValue()[idx] : ""));
            col.setPrefWidth((int) cd[2]);
            if ("Status".equals(label)) {
                col.setCellFactory(c -> new TableCell<String[], String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        String colour = "Approved".equals(v) ? "#16a34a" : "Rejected".equals(v) ? "#dc2626" : "#f59e0b";
                        setStyle("-fx-text-fill:" + colour + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
                    }
                });
            }
            tbl.getColumns().add(col);
        }

        TableColumn<String[], String> actCol = new TableColumn<>("Action");
        actCol.setPrefWidth(170);
        actCol.setCellFactory(c -> new TableCell<String[], String>() {
            final Button approveBtn = new Button("Approve");
            final Button rejectBtn  = new Button("Reject");
            {
                approveBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
                rejectBtn.setStyle("-fx-background-color:#ef4444; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
            }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                String[] row = getTableView().getItems().get(getIndex());
                String status = row.length > 8 ? row[8] : "Pending";
                boolean isPending = "Pending".equals(status) || status == null || status.isEmpty();
                approveBtn.setDisable(!isPending);
                rejectBtn.setDisable(!isPending);
                approveBtn.setOpacity(isPending ? 1.0 : 0.4);
                rejectBtn.setOpacity(isPending ? 1.0 : 0.4);
                approveBtn.setOnAction(e -> {
                    if (DashboardDataService.applyPayslipApproval(row[0], row[1], "Approved", d.currentUser.getFullName())) {
                        d.addTransactionToHistory("Payslip Approved: " + row[0]);
                        d.showAlert("Approved", "Payslip " + row[0] + " approved by " + d.currentUser.getFullName() + ".");
                        d.navigateTo(createPayrollApprovalView());
                    }
                });
                rejectBtn.setOnAction(e -> {
                    javafx.scene.control.TextInputDialog dlg = new javafx.scene.control.TextInputDialog();
                    dlg.setTitle("Reject Payslip");
                    dlg.setHeaderText("Provide a reason for rejection:");
                    dlg.setContentText("Remarks:");
                    dlg.showAndWait().ifPresent(remarks -> {
                        if (remarks.isBlank()) { d.showAlert("Required", "Rejection remarks are required."); return; }
                        if (DashboardDataService.applyPayslipApproval(row[0], row[1], "Rejected", d.currentUser.getFullName())) {
                            d.addTransactionToHistory("Payslip Rejected: " + row[0]);
                            d.showAlert("Rejected", "Payslip " + row[0] + " has been rejected.");
                            d.navigateTo(createPayrollApprovalView());
                        }
                    });
                });
                setGraphic(new HBox(6, approveBtn, rejectBtn));
            }
        });
        tbl.getColumns().add(actCol);

        java.util.List<String[]> rows = DashboardDataService.getPayslipsForApproval();
        tbl.getItems().setAll(rows);

        Label count = new Label(rows.size() + " payslip(s) found");
        count.setFont(Font.font("Segoe UI", 12));
        count.setTextFill(Color.web("#64748b"));

        layout.getChildren().addAll(header, sub, count, tbl);
        return layout;
    }

    VBox createITAccessRequestApprovalView() {
        if (!d.currentUser.isSupervisor()) {
            VBox denied = new VBox(new Label("Access denied. This view requires IT supervisor access."));
            denied.setAlignment(Pos.CENTER);
            denied.setPadding(new Insets(40));
            return denied;
        }
        DashboardDataService.ensureAccessRequestTable();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = d.createStandardHeader("Back to Dashboard", "Access Request Review — Pending Authorisations", "#dc2626");
        ((Button) header.getChildren().get(0)).setOnAction(e -> d.navigateBackToDashboard());

        Label sub = new Label("Elevated access requests submitted by IT staff require supervisor authorisation.");
        sub.setFont(Font.font("Segoe UI", 13));
        sub.setTextFill(Color.web("#64748b"));

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Pending", "Approved", "Rejected", "All");
        statusFilter.setValue("Pending");
        statusFilter.setStyle("-fx-pref-width:140;");
        HBox filterRow = new HBox(10, new Label("Show:"), statusFilter);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setStyle("-fx-focus-color:transparent; -fx-faint-focus-color:transparent; -fx-border-color:#e2e8f0; -fx-border-radius:6;");
        tbl.setPrefHeight(400);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        Object[][] colDefs = {
            {"ID",           0,  50},
            {"Employee",     1, 130},
            {"Department",   3,  95},
            {"System",       4, 110},
            {"Access Level", 5,  90},
            {"Reason",       6, 130},
            {"Requested By", 7, 110},
            {"Status",       9,  75}
        };
        for (Object[] cd : colDefs) {
            String label = (String) cd[0];
            int idx = (int) cd[1];
            TableColumn<String[], String> col = new TableColumn<>(label);
            col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().length > idx ? d.getValue()[idx] : ""));
            col.setPrefWidth((int) cd[2]);
            if ("Status".equals(label)) {
                col.setCellFactory(c -> new TableCell<String[], String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        String colour = "Approved".equals(v) ? "#16a34a" : "Rejected".equals(v) ? "#dc2626" : "#f59e0b";
                        setStyle("-fx-text-fill:" + colour + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
                    }
                });
            }
            tbl.getColumns().add(col);
        }

        TableColumn<String[], String> actCol = new TableColumn<>("Action");
        actCol.setPrefWidth(170);
        actCol.setCellFactory(c -> new TableCell<String[], String>() {
            final Button approveBtn = new Button("Approve");
            final Button rejectBtn  = new Button("Reject");
            {
                approveBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
                rejectBtn.setStyle("-fx-background-color:#ef4444; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
            }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                String[] row = getTableView().getItems().get(getIndex());
                boolean isPending = "Pending".equals(row.length > 9 ? row[9] : "Pending");
                approveBtn.setDisable(!isPending); rejectBtn.setDisable(!isPending);
                approveBtn.setOpacity(isPending ? 1.0 : 0.4);
                rejectBtn.setOpacity(isPending ? 1.0 : 0.4);
                approveBtn.setOnAction(e -> {
                    if (DashboardDataService.applyAccessRequestDecision(row[0], "Approved", d.currentUser.getFullName(), "")) {
                        d.addTransactionToHistory("Access Request #" + row[0] + " Approved");
                        d.showAlert("Approved", "Access request for " + row[1] + " has been approved.");
                        d.navigateTo(createITAccessRequestApprovalView());
                    }
                });
                rejectBtn.setOnAction(e -> {
                    javafx.scene.control.TextInputDialog dlg = new javafx.scene.control.TextInputDialog();
                    dlg.setTitle("Reject Access Request");
                    dlg.setHeaderText("Provide a reason for rejection:");
                    dlg.setContentText("Remarks:");
                    dlg.showAndWait().ifPresent(remarks -> {
                        if (remarks.isBlank()) { d.showAlert("Required", "Rejection remarks are required."); return; }
                        if (DashboardDataService.applyAccessRequestDecision(row[0], "Rejected", d.currentUser.getFullName(), remarks)) {
                            d.addTransactionToHistory("Access Request #" + row[0] + " Rejected");
                            d.showAlert("Rejected", "Access request for " + row[1] + " has been rejected.");
                            d.navigateTo(createITAccessRequestApprovalView());
                        }
                    });
                });
                setGraphic(new HBox(6, approveBtn, rejectBtn));
            }
        });
        tbl.getColumns().add(actCol);

        Runnable loadRows = () -> {
            String filter = statusFilter.getValue();
            tbl.getItems().setAll(DashboardDataService.getAccessRequests(filter));
        };
        statusFilter.setOnAction(e -> loadRows.run());
        loadRows.run();

        layout.getChildren().addAll(header, sub, filterRow, tbl);
        return layout;
    }

    void openSubmitAccessRequestDialog(Runnable onSuccess) {
        DashboardDataService.ensureAccessRequestTable();
        javafx.stage.Stage dialog = new javafx.stage.Stage();
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dialog.setTitle("Submit Access Request");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:#f8fafc;");
        root.setPrefWidth(420);

        Label title = new Label("Request Elevated System Access");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#0f172a"));

        Label empLbl = new Label("Employee (Emp ID):");
        empLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField empField = new TextField();
        empField.setPromptText("e.g. 10005");

        Label sysLbl = new Label("System / Application:");
        sysLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> sysBox = new ComboBox<>();
        sysBox.getItems().addAll("Payroll System", "HR System", "Database Server", "Network Admin", "File Server", "ERP System", "Other");
        sysBox.setValue("Payroll System");
        sysBox.setPrefWidth(300);

        Label lvlLbl = new Label("Access Level Requested:");
        lvlLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> lvlBox = new ComboBox<>();
        lvlBox.getItems().addAll("Read Only", "Read/Write", "Admin", "Super Admin");
        lvlBox.setValue("Read Only");
        lvlBox.setPrefWidth(300);

        Label reasonLbl = new Label("Reason / Business Justification:");
        reasonLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        javafx.scene.control.TextArea reasonArea = new javafx.scene.control.TextArea();
        reasonArea.setPromptText("Describe why this access is needed...");
        reasonArea.setPrefRowCount(3);
        reasonArea.setWrapText(true);

        Button submitBtn = new Button("Submit Request");
        submitBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        submitBtn.setOnAction(e -> {
            String empId = empField.getText().trim();
            String reason = reasonArea.getText().trim();
            if (empId.isEmpty()) { d.showAlert("Required", "Employee ID is required."); return; }
            if (reason.isEmpty()) { d.showAlert("Required", "Please provide a reason for this request."); return; }
            String empName = DashboardDataService.resolveEmployeeName(empId);
            String dept    = DashboardDataService.resolveEmployeeDept(empId);
            if (DashboardDataService.submitAccessRequest(empId, empName, dept, sysBox.getValue(), lvlBox.getValue(), reason, d.currentUser.getFullName())) {
                dialog.close();
                if (onSuccess != null) onSuccess.run();
                d.showAlert("Request Submitted", "Access request for employee " + empId + " has been submitted for supervisor review.");
            }
        });

        HBox buttons = new HBox(10, submitBtn, cancelBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        root.getChildren().addAll(title, empLbl, empField, sysLbl, sysBox, lvlLbl, lvlBox, reasonLbl, reasonArea, buttons);

        dialog.setScene(new javafx.scene.Scene(root));
        dialog.show();
    }

    VBox createPayrollSummaryCard(String title, String value, String color) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(20));
        card.setStyle(
            "-fx-background-color: white; " +
            "-fx-background-radius: 10; " +
            "-fx-border-color: " + color + "; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 10; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);"
        );
        card.setPrefWidth(250);
        card.setAlignment(Pos.CENTER);
        
        VBox content = new VBox(5);
        content.setAlignment(Pos.CENTER);
        
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 12));
        titleLbl.setTextFill(Color.web("#64748b"));
        
        Label valueLbl = new Label(value);
        valueLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        valueLbl.setTextFill(Color.web(color));
        
        content.getChildren().addAll(titleLbl, valueLbl);
        card.getChildren().add(content);
        
        return card;
    }

    static double parseDoubleSafe(String s) {
        if (s == null || s.isEmpty()) return 0.0;
        try { return Double.parseDouble(s.replaceAll("[^\\d.\\-]", "")); }
        catch (NumberFormatException e) { return 0.0; }
    }

    TableColumn<String[], String> mkRptCol(String header, int idx, double width) {
        TableColumn<String[], String> col = new TableColumn<>(header);
        col.setPrefWidth(width);
        col.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(
            cd.getValue() != null && idx < cd.getValue().length ? cd.getValue()[idx] : ""));
        return col;
    }
}
