package com.motorph.payroll.javafx;

import com.motorph.payroll.service.PayrollService;
import com.motorph.payroll.service.impl.PayrollServiceImpl;
import com.motorph.payroll.util.PayrollCalculator;
import com.motorph.payroll.service.impl.PayrollCalculatorFactory;
import com.motorph.payroll.model.payroll.PayrollGenerationResult;
import com.motorph.payroll.model.payroll.PayrollSummaryReport;
import com.motorph.payroll.model.auth.User;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import com.motorph.payroll.util.UIUtils;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.net.URL;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ResourceBundle;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Optional;

/**
 * Controller for Payroll Management Module
 * Handles payroll generation, payslip creation, and reporting
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Controller intentionally stores the injected session user.")
public class PayrollManagementController implements Initializable {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PayrollManagementController.class);

    
    @FXML private TabPane payrollTabPane;
    
    // Holds the generated payroll data until the user confirms saving to the database
    private PayrollGenerationResult pendingPayrollResults;
    
    // Payroll Generation Tab
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<String> payrollTypeComboBox;
    @FXML private TextField employeeIdField;
    @FXML private Button generatePayrollButton;
    @FXML private Button saveToDatabaseButton;
    @FXML private TextArea payrollStatusTextArea;
    @FXML private ProgressBar payrollProgressBar;
    @FXML private TableView<PayrollResult> payrollResultsTable;
    @FXML private TableColumn<PayrollResult, String> employeeIdColumn;
    @FXML private TableColumn<PayrollResult, String> payslipNoColumn;
    @FXML private TableColumn<PayrollResult, Double> basicPayColumn;
    @FXML private TableColumn<PayrollResult, Integer> daysWorkedColumn;
    @FXML private TableColumn<PayrollResult, Double> overtimeHoursColumn;
    @FXML private TableColumn<PayrollResult, Double> grossIncomeColumn;
    @FXML private TableColumn<PayrollResult, Double> totalDeductionsColumn;
    @FXML private TableColumn<PayrollResult, Double> netIncomeColumn;
    @FXML private TableColumn<PayrollResult, String> generatedByColumn;
    @FXML private TableColumn<PayrollResult, String> statusColumn;

    // Payroll Simulation Tab
    @FXML private TextField simBaseSalaryField;
    @FXML private TextField simRiceSubsidyField;
    @FXML private TextField simPhoneAllowanceField;
    @FXML private TextField simClothingAllowanceField;
    @FXML private TextField simOvertimeHoursField;

    @FXML private CheckBox simOverrideTaxCheck;
    @FXML private TextField simTaxOverrideField;
    @FXML private CheckBox simOverrideSssCheck;
    @FXML private TextField simSssOverrideField;
    @FXML private CheckBox simOverridePhilhealthCheck;
    @FXML private TextField simPhilhealthOverrideField;
    @FXML private CheckBox simOverridePagibigCheck;
    @FXML private TextField simPagibigOverrideField;
    @FXML private CheckBox simOverrideBenefitsCheck;
    @FXML private TextField simBenefitsOverrideField;

    @FXML private Button calculateSimulationButton;

    @FXML private Label simGrossIncomeValue;
    @FXML private Label simTaxValue;
    @FXML private Label simSssValue;
    @FXML private Label simPhilhealthValue;
    @FXML private Label simPagibigValue;
    @FXML private Label simBenefitsValue;
    @FXML private Label simTotalDeductionsValue;
    @FXML private Label simNetPayValue;

    @FXML private TextArea simulationNotesTextArea;
    
    // Monthly Report Tab
    @FXML private ComboBox<Integer> yearComboBox;
    @FXML private ComboBox<String> monthComboBox;
    @FXML private Button generateReportButton;
    @FXML private TextArea reportStatusTextArea;
    @FXML private TableView<ReportSummary> reportSummaryTable;
    @FXML private TableColumn<ReportSummary, String> departmentColumn;
    @FXML private TableColumn<ReportSummary, Integer> employeeCountColumn;
    @FXML private TableColumn<ReportSummary, Double> totalPayColumn;
    
    private PayrollService payrollService;
    private User currentUser;
    private ObservableList<PayrollResult> payrollResults = FXCollections.observableArrayList();
    private ObservableList<ReportSummary> reportSummaries = FXCollections.observableArrayList();
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        payrollService = new PayrollServiceImpl();
        setupUI();
        setupEventHandlers();
    }
    
    public void setCurrentUser(User user) {
        this.currentUser = user;
    }
    
    private void setupUI() {
        // Setup payroll type combo box
        payrollTypeComboBox.getItems().addAll(
            "Full Payroll Run",
            "Individual Employee",
            "Department Only"
        );
        payrollTypeComboBox.setValue("Full Payroll Run");
        
        // Setup year and month combo boxes
        for (int year = 2020; year <= 2030; year++) {
            yearComboBox.getItems().add(year);
        }
        yearComboBox.setValue(LocalDate.now().getYear());
        
        monthComboBox.getItems().addAll(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        );
        monthComboBox.setValue(LocalDate.now().getMonth().toString());
        
        // Setup tables
        setupPayrollResultsTable();
        setupReportSummaryTable();
        
        // Set default dates
        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);
        LocalDate monthEnd = now.withDayOfMonth(now.lengthOfMonth());
        
        startDatePicker.setValue(monthStart);
        endDatePicker.setValue(monthEnd);

        setupSimulationDefaults();
    }
    
    private void setupEventHandlers() {
        // Set up payroll generation event handler
        generatePayrollButton.setOnAction(e -> {
            try {
                handleGeneratePayroll();
            } catch (Exception ex) {
                log.error("CRITICAL ERROR in Generate Payroll button handler: " + ex.getMessage());
                log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                showAlert("Critical Error", "Failed to generate payroll: " + ex.getMessage() + "\n\nPlease check the console for detailed error information.");
            }
        });

        if (calculateSimulationButton != null) {
            calculateSimulationButton.setOnAction(e -> {
                try {
                    handleCalculateSimulation();
                } catch (Exception ex) {
                    log.error("CRITICAL ERROR in Simulation Calculate handler: " + ex.getMessage());
                    log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                    showAlert("Critical Error", "Failed to calculate simulation: " + ex.getMessage());
                }
            });
        }

        setupSimulationOverrideHandlers();
        
        saveToDatabaseButton.setOnAction(e -> {
            try {
                if (pendingPayrollResults == null) {
                    showAlert("Error", "No payroll data to save. Please generate payroll first.");
                    return;
                }
                
                if (payrollResults.isEmpty()) {
                    showAlert("No Data", "No employee data to save.");
                    return;
                }
                
                Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                confirmAlert.setTitle("Confirm Save");
                confirmAlert.setHeaderText("Save Payroll to Database");
                confirmAlert.setContentText("Save " + payrollResults.size() + " payroll records to database?");
                
                Optional<ButtonType> result = confirmAlert.showAndWait();
                if (result.isPresent() && result.get() == ButtonType.OK) {
                    savePayrollDirectly();
                }
            } catch (Exception ex) {
                log.error("CRITICAL ERROR in Save to Database button handler: " + ex.getMessage());
                log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                showAlert("Critical Error", "Failed to save payroll: " + ex.getMessage());
                saveToDatabaseButton.setDisable(false);
                payrollProgressBar.setVisible(false);
            }
        });
        
        // Generate report button
        generateReportButton.setOnAction(e -> handleGenerateReport());
        
        // Payroll type change
        payrollTypeComboBox.setOnAction(e -> handlePayrollTypeChange());
        
        // Date validation
        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> validatePayrollDates());
        endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> validatePayrollDates());
    }

    private void setupSimulationDefaults() {
        if (simRiceSubsidyField != null && simRiceSubsidyField.getText().isBlank()) {
            simRiceSubsidyField.setText("0");
        }
        if (simPhoneAllowanceField != null && simPhoneAllowanceField.getText().isBlank()) {
            simPhoneAllowanceField.setText("0");
        }
        if (simClothingAllowanceField != null && simClothingAllowanceField.getText().isBlank()) {
            simClothingAllowanceField.setText("0");
        }
        if (simOvertimeHoursField != null && simOvertimeHoursField.getText().isBlank()) {
            simOvertimeHoursField.setText("0");
        }
        setOverrideEnabled(simOverrideTaxCheck, simTaxOverrideField);
        setOverrideEnabled(simOverrideSssCheck, simSssOverrideField);
        setOverrideEnabled(simOverridePhilhealthCheck, simPhilhealthOverrideField);
        setOverrideEnabled(simOverridePagibigCheck, simPagibigOverrideField);
        setOverrideEnabled(simOverrideBenefitsCheck, simBenefitsOverrideField);

        if (simulationNotesTextArea != null) {
            simulationNotesTextArea.setText("Simulation is for planning only and is not saved to the database.");
        }
    }

    private void setupSimulationOverrideHandlers() {
        if (simOverrideTaxCheck != null) {
            simOverrideTaxCheck.selectedProperty().addListener((obs, oldVal, newVal) -> setOverrideEnabled(simOverrideTaxCheck, simTaxOverrideField));
        }
        if (simOverrideSssCheck != null) {
            simOverrideSssCheck.selectedProperty().addListener((obs, oldVal, newVal) -> setOverrideEnabled(simOverrideSssCheck, simSssOverrideField));
        }
        if (simOverridePhilhealthCheck != null) {
            simOverridePhilhealthCheck.selectedProperty().addListener((obs, oldVal, newVal) -> setOverrideEnabled(simOverridePhilhealthCheck, simPhilhealthOverrideField));
        }
        if (simOverridePagibigCheck != null) {
            simOverridePagibigCheck.selectedProperty().addListener((obs, oldVal, newVal) -> setOverrideEnabled(simOverridePagibigCheck, simPagibigOverrideField));
        }
        if (simOverrideBenefitsCheck != null) {
            simOverrideBenefitsCheck.selectedProperty().addListener((obs, oldVal, newVal) -> setOverrideEnabled(simOverrideBenefitsCheck, simBenefitsOverrideField));
        }
    }

    private void setOverrideEnabled(CheckBox checkBox, TextField field) {
        if (field == null) {
            return;
        }
        boolean enabled = checkBox != null && Boolean.TRUE.equals(checkBox.isSelected());
        field.setDisable(!enabled);
        if (!enabled) {
            field.clear();
        }
    }
    
    private void setupPayrollResultsTable() {
        // Basic Information
        employeeIdColumn.setCellValueFactory(new PropertyValueFactory<>("employeeId"));
        payslipNoColumn.setCellValueFactory(new PropertyValueFactory<>("payslipNo"));
        
        basicPayColumn.setCellValueFactory(new PropertyValueFactory<>("basicPay"));
        daysWorkedColumn.setCellValueFactory(new PropertyValueFactory<>("daysWorked"));
        overtimeHoursColumn.setCellValueFactory(new PropertyValueFactory<>("overtimeHours"));
        grossIncomeColumn.setCellValueFactory(new PropertyValueFactory<>("grossIncome"));
        totalDeductionsColumn.setCellValueFactory(new PropertyValueFactory<>("totalDeductions"));
        netIncomeColumn.setCellValueFactory(new PropertyValueFactory<>("netIncome"));
        
        // Additional Info
        generatedByColumn.setCellValueFactory(new PropertyValueFactory<>("generatedBy"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        
        // Custom cell factory for status column with color coding
        statusColumn.setCellFactory(col -> new TableCell<PayrollResult, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    if ("Saved".equals(status)) {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #000000;");
                    }
                }
            }
        });
        
        // Format currency columns
        formatCurrencyColumn(basicPayColumn);
        formatCurrencyColumn(grossIncomeColumn);
        formatCurrencyColumn(totalDeductionsColumn);
        formatCurrencyColumn(netIncomeColumn);
        
        // Format decimal columns
        formatDecimalColumn(overtimeHoursColumn);
        
        payrollResultsTable.setItems(payrollResults);
    }
    
    private <T> void formatCurrencyColumn(TableColumn<T, Double> column) {
        column.setCellFactory(col -> new TableCell<T, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("₱%,.2f", item));
                }
            }
        });
    }
    
    private <T> void formatDecimalColumn(TableColumn<T, Double> column) {
        column.setCellFactory(col -> new TableCell<T, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });
    }
    
    private void setupReportSummaryTable() {
        departmentColumn.setCellValueFactory(new PropertyValueFactory<>("department"));
        employeeCountColumn.setCellValueFactory(new PropertyValueFactory<>("employeeCount"));
        totalPayColumn.setCellValueFactory(new PropertyValueFactory<>("totalPay"));
        
        reportSummaryTable.setItems(reportSummaries);
    }
    
    private void handleGeneratePayroll() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        String type = payrollTypeComboBox.getValue();
        
        if (start == null || end == null || type == null) {
            showAlert("Error", "Please fill in all fields");
            return;
        }
        
        if (start.isAfter(end)) {
            showAlert("Error", "Start date cannot be after end date");
            return;
        }

        // Clear previous results
        payrollResults.clear();
        payrollStatusTextArea.clear();
        payrollProgressBar.setVisible(true);
        payrollProgressBar.setProgress(0);
        
        // Disable buttons during generation
        generatePayrollButton.setDisable(true);
        saveToDatabaseButton.setDisable(true);
        
        try {
            List<Map<String, Object>> employeeData = payrollService.getEmployeeDataForPayroll(start, end);
            
            // Create result object
            PayrollGenerationResult result = new PayrollGenerationResult();
            result.markAsSuccessful("Payroll generated successfully");
            result.setPeriodStart(start);
            result.setPeriodEnd(end);
            result.setTotalEmployees(employeeData.size());
            
            // Calculate actual payroll totals
            double totalGross = 0.0;
            
            for (Map<String, Object> emp : employeeData) {
                String empId = emp.get("emp_id").toString();
                double basicPay = ((Number) emp.getOrDefault("basic_salary", 0.0)).doubleValue();
                double riceSubsidy = ((Number) emp.getOrDefault("rice_subsidy", 0.0)).doubleValue();
                double phoneAllowance = ((Number) emp.getOrDefault("phone_allowance", 0.0)).doubleValue();
                double clothingAllowance = ((Number) emp.getOrDefault("clothing_allowance", 0.0)).doubleValue();
                
                int actualDaysWorked = payrollService.getActualDaysWorked(empId, start, end);
                double overtimeHours = payrollService.getActualOvertimeHours(empId, start, end);
                int lateMinutes = payrollService.getActualLateMinutes(empId, start, end);

                double dailyRate = basicPay / 30;   // Philippine standard: 30-day divisor
                double basicIncome = actualDaysWorked * dailyRate;
                double overtimeIncome = payrollService.calculateOvertimePay(basicPay, overtimeHours);
                double holidayPay = payrollService.calculateHolidayPay(empId, start, end, dailyRate);

                // If no days worked, zero out all derived amounts
                double totalAllowances = 0.0;
                double grossIncome = 0.0;
                double sssDeduction = 0.0;
                double philhealthDeduction = 0.0;
                double pagibigDeduction = 0.0;
                double lateDeduction = 0.0;
                double taxDeduction = 0.0;
                double totalDeductions = 0.0;
                double netIncome = 0.0;
                
                if (actualDaysWorked > 0) {
                    totalAllowances = riceSubsidy + phoneAllowance + clothingAllowance;
                    grossIncome = basicIncome + overtimeIncome + holidayPay + totalAllowances;

                    sssDeduction = payrollService.calculateSSSDeduction(basicPay);
                    philhealthDeduction = payrollService.calculatePhilHealthDeduction(basicPay);
                    pagibigDeduction = payrollService.calculatePagIbigDeduction(basicPay);

                    lateDeduction = payrollService.calculateLateDeduction(basicPay, lateMinutes);

                    double taxableIncome = grossIncome - sssDeduction - philhealthDeduction - pagibigDeduction;
                    taxDeduction = payrollService.calculateTaxDeduction(taxableIncome);
                    totalDeductions = sssDeduction + philhealthDeduction + pagibigDeduction + taxDeduction + lateDeduction;
                    netIncome = grossIncome - totalDeductions;
                }

                String payslipNo = String.format("%d-%s", end.getDayOfMonth(), start.toString());
                String generatedBy = currentUser != null ? currentUser.getFullName() : "System";
                
                PayrollResult payrollResult = new PayrollResult(
                    empId, payslipNo, basicPay, actualDaysWorked, 
                    overtimeHours, grossIncome, totalDeductions, 
                    netIncome, generatedBy, "Preview"
                );
                
                payrollResults.add(payrollResult);
                
                // Accumulate totals
                totalGross += grossIncome;
            }
            
            result.setTotalPayrollAmount(totalGross);
            result.setMessage("Actual payroll generated successfully");
            
            pendingPayrollResults = result;
            
            payrollStatusTextArea.setText("Payroll Generation Preview Completed!\n\n" +
                "Period: " + start + " to " + end + "\n" +
                "Type: " + type + "\n" +
                "Total Employees: " + result.getTotalEmployees() + "\n" +
                "Total Gross Pay: ₱" + String.format("%,.2f", result.getTotalPayrollAmount()) + "\n" +
                "Generated By: " + currentUser.getFullName() + "\n\n" +
                "REVIEW RESULTS BELOW\n" +
                "Click 'Save to Database' to commit these results");
            
            saveToDatabaseButton.setDisable(false);
            payrollProgressBar.setVisible(false);
            
            showAlert("Success", "Payroll preview completed! Please review the results before saving to database.");

        } catch (Exception e) {
            log.error("ERROR in payroll generation: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            
            payrollStatusTextArea.setText("Payroll Generation Failed!\n\n" + e.getMessage());
            payrollProgressBar.setVisible(false);
            generatePayrollButton.setDisable(false);
            saveToDatabaseButton.setDisable(true);
            
            showAlert("Error", "Payroll generation failed: " + e.getMessage());
        }
    }

    private void handleCalculateSimulation() {
        if (simBaseSalaryField == null) {
            showAlert("Error", "Simulation tab is not fully initialized.");
            return;
        }

        double baseSalary = parseRequiredAmount(simBaseSalaryField, "Base Salary (Monthly)");
        double rice = parseOptionalAmount(simRiceSubsidyField);
        double phone = parseOptionalAmount(simPhoneAllowanceField);
        double clothing = parseOptionalAmount(simClothingAllowanceField);
        double overtimeHours = parseOptionalAmount(simOvertimeHoursField);

        PayrollComputationEmployee employeeForOvertime = new PayrollComputationEmployee(
            "SIM",
            "N/A",
            "N/A",
            "N/A",
            "N/A",
            LocalDate.now(),
            baseSalary
        );

        PayrollCalculator enhancedCalculator = PayrollCalculatorFactory.getCalculator(employeeForOvertime);
        double overtimePay = enhancedCalculator.calculateOvertimePay(employeeForOvertime, overtimeHours);

        double grossIncome = baseSalary + rice + phone + clothing + overtimePay;

        SimulationDeductions computed = computeEnhancedDeductionsBreakdown(grossIncome);

        double tax = resolveOverrideOrComputed(simOverrideTaxCheck, simTaxOverrideField, computed.tax);
        double sss = resolveOverrideOrComputed(simOverrideSssCheck, simSssOverrideField, computed.sss);
        double philhealth = resolveOverrideOrComputed(simOverridePhilhealthCheck, simPhilhealthOverrideField, computed.philhealth);
        double pagibig = resolveOverrideOrComputed(simOverridePagibigCheck, simPagibigOverrideField, computed.pagibig);
        double benefits = resolveOverrideOrComputed(simOverrideBenefitsCheck, simBenefitsOverrideField, computed.benefits);

        double totalDeductions = tax + sss + philhealth + pagibig + benefits;
        double netPay = grossIncome - totalDeductions;

        setMoneyLabel(simGrossIncomeValue, grossIncome);
        setMoneyLabel(simTaxValue, tax);
        setMoneyLabel(simSssValue, sss);
        setMoneyLabel(simPhilhealthValue, philhealth);
        setMoneyLabel(simPagibigValue, pagibig);
        setMoneyLabel(simBenefitsValue, benefits);
        setMoneyLabel(simTotalDeductionsValue, totalDeductions);
        setMoneyLabel(simNetPayValue, netPay);

        if (simulationNotesTextArea != null) {
            simulationNotesTextArea.setText(
                "Computed using enhanced rules with optional overrides.\n" +
                "Overtime Pay: ₱" + String.format("%,.2f", overtimePay) + "\n" +
                "This simulation is not saved to the database."
            );
        }
    }

    private static final class SimulationDeductions {
        private final double tax;
        private final double sss;
        private final double philhealth;
        private final double pagibig;
        private final double benefits;

        private SimulationDeductions(double tax, double sss, double philhealth, double pagibig, double benefits) {
            this.tax = tax;
            this.sss = sss;
            this.philhealth = philhealth;
            this.pagibig = pagibig;
            this.benefits = benefits;
        }
    }

    private SimulationDeductions computeEnhancedDeductionsBreakdown(double grossIncome) {
        double sss        = payrollService.calculateSSSDeduction(grossIncome);
        double philhealth = payrollService.calculatePhilHealthDeduction(grossIncome);
        double pagibig    = payrollService.calculatePagIbigDeduction(grossIncome);
        double taxableIncome = grossIncome - sss - philhealth - pagibig;
        double tax        = payrollService.calculateTaxDeduction(taxableIncome);

        // Simulation-only benefits estimate (not a statutory deduction)
        double benefits = 0.0;
        if (grossIncome > 50000) {
            benefits += 1500;
        } else if (grossIncome > 25000) {
            benefits += 800;
        } else {
            benefits += 400;
        }
        benefits += 200;
        benefits += grossIncome * 0.05;

        return new SimulationDeductions(tax, sss, philhealth, pagibig, benefits);
    }

    private double resolveOverrideOrComputed(CheckBox overrideCheck, TextField overrideField, double computedValue) {
        if (overrideCheck != null && overrideCheck.isSelected()) {
            double value = parseOptionalAmount(overrideField);
            if (value < 0) {
                return 0.0;
            }
            return value;
        }
        return computedValue;
    }

    private double parseRequiredAmount(TextField field, String label) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return parseAmountOrThrow(field.getText(), label);
    }

    private double parseOptionalAmount(TextField field) {
        if (field == null || field.getText() == null || field.getText().isBlank()) {
            return 0.0;
        }
        return parseAmountOrThrow(field.getText(), "Amount");
    }

    private double parseAmountOrThrow(String raw, String label) {
        try {
            String normalized = raw.replace(",", "").trim();
            double value = Double.parseDouble(normalized);
            if (value < 0) {
                throw new IllegalArgumentException(label + " cannot be negative.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number for " + label + ".");
        }
    }

    private void setMoneyLabel(Label label, double amount) {
        if (label == null) {
            return;
        }
        label.setText(String.format("₱%,.2f", amount));
    }

    private static final class PayrollComputationEmployee extends com.motorph.payroll.model.employee.Employee {
        private PayrollComputationEmployee(String employeeId, String firstName, String lastName, String position, String department, LocalDate hireDate, double baseSalary) {
            super(employeeId, firstName, lastName, position, department, hireDate, baseSalary);
        }

        @Override
        public double calculateBonus() {
            return 0.0;
        }

        @Override
        public String getEmployeeType() {
            return "Computation";
        }

        @Override
        public double getMaxLeaveDays() {
            return 0.0;
        }
    }

 
    
    private void savePayrollDirectly() {
        try {
            payrollStatusTextArea.setText("Saving payroll to database...");
            payrollProgressBar.setVisible(true);
            saveToDatabaseButton.setDisable(true);
            
            List<Map<String, Object>> payrollData = new ArrayList<>();
            for (PayrollResult result : payrollResults) {
                Map<String, Object> data = new HashMap<>();
                data.put("payslipNo", result.getPayslipNo());
                data.put("employeeId", result.getEmployeeId());
                data.put("basicPay", result.getBasicPay());
                data.put("daysWorked", result.getDaysWorked());
                data.put("overtimeHours", result.getOvertimeHours());
                data.put("grossIncome", result.getGrossIncome());
                data.put("totalDeductions", result.getTotalDeductions());
                data.put("netIncome", result.getNetIncome());
                payrollData.add(data);
            }
            
            LocalDate start = pendingPayrollResults.getPeriodStart();
            LocalDate end = pendingPayrollResults.getPeriodEnd();
            
            boolean success = payrollService.savePayrollData(payrollData, start, end);
            
            if (success) {
                for (PayrollResult result : payrollResults) {
                    result.setStatus("Saved");
                }
                payrollResultsTable.refresh();
                payrollStatusTextArea.setText("✅ PAYROLL SAVED SUCCESSFULLY!\n\n" +
                    "Period: " + start + " to " + end + "\n" +
                    "Total Employees: " + payrollResults.size() + "\n" +
                    "Total Gross Pay: ₱" + String.format("%,.2f", pendingPayrollResults.getTotalPayrollAmount()) + "\n" +
                    "Status: All records saved to database");
            } else {
                payrollStatusTextArea.setText("❌ PAYROLL SAVE FAILED!\n\n" +
                    "Please check the logs for details and try again.");
                saveToDatabaseButton.setDisable(false);
            }
            
            payrollProgressBar.setVisible(false);
            
        } catch (Exception e) {
            log.error("ERROR saving payroll: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            
            payrollStatusTextArea.setText("❌ PAYROLL SAVE FAILED!\n\n" + e.getMessage());
            saveToDatabaseButton.setDisable(false);
        }
    }
    
    private void handleGenerateReport() {
        Integer year = yearComboBox.getValue();
        String monthName = monthComboBox.getValue();
        
        if (year == null || monthName == null) {
            showAlert("Error", "Please select year and month");
            return;
        }
        
        int month = java.time.Month.valueOf(monthName.toUpperCase()).getValue();
        YearMonth yearMonth = YearMonth.of(year, month);
        
        reportStatusTextArea.setText("Generating monthly report...\n");
        
        new Thread(() -> {
            try {
                PayrollSummaryReport report = payrollService.generateMonthlySummaryReport(yearMonth);
                
                javafx.application.Platform.runLater(() -> {
                    if (report.getReportId() != null) {
                        reportStatusTextArea.setText(
                            "Monthly report generated successfully!\n" +
                            "Report ID: " + report.getReportId() + "\n" +
                            "Period: " + yearMonth + "\n" +
                            "Total Employees: " + report.getTotalEmployees() + "\n" +
                            "Total Gross Payroll: ₱" + String.format("%,.2f", report.getTotalGrossPayroll()) + "\n" +
                            "Total Net Payroll: ₱" + String.format("%,.2f", report.getTotalNetPayroll()) + "\n" +
                            "Average Gross Salary: ₱" + String.format("%,.2f", report.getAverageGrossSalary())
                        );
                        
                        // Update report summary table
                        updateReportSummaryTable(report);
                        
                        showAlert("Success", "Monthly report generated successfully!");
                    } else {
                        reportStatusTextArea.setText("Report generation failed");
                        showAlert("Error", "Report generation failed");
                    }
                });
                
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    reportStatusTextArea.setText("Error: " + e.getMessage());
                    showAlert("Error", "An error occurred: " + e.getMessage());
                });
            }
        }).start();
    }
    
    private void handlePayrollTypeChange() {
        String type = payrollTypeComboBox.getValue();
        employeeIdField.setDisable(!"Individual Employee".equals(type));
    }
    
    private void validatePayrollDates() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        
        boolean valid = start != null && end != null && !start.isAfter(end);
        generatePayrollButton.setDisable(!valid);
    }
    
    private void updatePayrollResultsTablePreview(PayrollGenerationResult result) {
        payrollResults.clear();
        try {
            List<Map<String, Object>> employeeData = payrollService.getEmployeeDataForPayroll(
                result.getPeriodStart(), result.getPeriodEnd());
            
            for (Map<String, Object> record : employeeData) {
                String empId = record.get("emp_id").toString();
                String payslipNo = String.format("%d-%s", result.getPeriodEnd().getDayOfMonth(), result.getPeriodStart().toString());
                double basicPay = ((Number) record.getOrDefault("basic_salary", 0.0)).doubleValue();
                
                double dailyRate = basicPay / 30;  // Philippine standard: 30-day divisor
                int actualDaysWorked = payrollService.getActualDaysWorked(empId, result.getPeriodStart(), result.getPeriodEnd());
                double overtimeHours = payrollService.getActualOvertimeHours(empId, result.getPeriodStart(), result.getPeriodEnd());
                int lateMinutes = payrollService.getActualLateMinutes(empId, result.getPeriodStart(), result.getPeriodEnd());
                double riceSubsidy = ((Number) record.getOrDefault("rice_subsidy", 0.0)).doubleValue();
                double phoneAllowance = ((Number) record.getOrDefault("phone_allowance", 0.0)).doubleValue();
                double clothingAllowance = ((Number) record.getOrDefault("clothing_allowance", 0.0)).doubleValue();
                double basicIncome = actualDaysWorked * dailyRate;
                double overtimeIncome = payrollService.calculateOvertimePay(basicPay, overtimeHours);
                double holidayPay = payrollService.calculateHolidayPay(
                    empId, result.getPeriodStart(), result.getPeriodEnd(), dailyRate);

                // If no days worked, zero out all derived amounts
                double totalAllowances = 0.0;
                double grossIncome = 0.0;
                double sssDeduction = 0.0;
                double philhealthDeduction = 0.0;
                double pagibigDeduction = 0.0;
                double lateDeduction = 0.0;
                double taxDeduction = 0.0;
                double totalDeductions = 0.0;
                double netIncome = 0.0;
                
                if (actualDaysWorked > 0) {
                    totalAllowances = riceSubsidy + phoneAllowance + clothingAllowance;
                    grossIncome = basicIncome + overtimeIncome + holidayPay + totalAllowances;
                    sssDeduction = payrollService.calculateSSSDeduction(basicPay);
                    philhealthDeduction = payrollService.calculatePhilHealthDeduction(basicPay);
                    pagibigDeduction = payrollService.calculatePagIbigDeduction(basicPay);
                    lateDeduction = payrollService.calculateLateDeduction(basicPay, lateMinutes);

                    double taxableIncome = grossIncome - sssDeduction - philhealthDeduction - pagibigDeduction;
                    taxDeduction = payrollService.calculateTaxDeduction(taxableIncome);

                    totalDeductions = sssDeduction + philhealthDeduction + pagibigDeduction + taxDeduction + lateDeduction;
                    netIncome = grossIncome - totalDeductions;
                }
                
                String generatedBy = currentUser != null ? currentUser.getFullName() : "Unknown";
                String status = "Preview";
                
                payrollResults.add(new PayrollResult(
                    empId, payslipNo, basicPay, actualDaysWorked, 
                    overtimeHours, grossIncome, totalDeductions, 
                    netIncome, generatedBy, status
                ));
            }

        } catch (Exception e) {
            log.error("Error creating payroll preview: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    private void updatePayrollResultsTable(PayrollGenerationResult result) {
        payrollResults.clear();

        try {
            if (result.getPeriodStart() == null || result.getPeriodEnd() == null) {
                log.error("ERROR: Period dates are null, cannot fetch payroll results");
                return;
            }
            
            List<Map<String, Object>> payrollData = payrollService.getPayrollTransactions(
                result.getPeriodStart(), result.getPeriodEnd());
            
            for (Map<String, Object> record : payrollData) {
                String empId = record.get("emp_id").toString();
                String payslipNo = record.get("payslip_no") != null ? record.get("payslip_no").toString() : "";
                double basicPay = ((Number) record.getOrDefault("basic_pay", 0.0)).doubleValue();
                int daysWorked = ((Number) record.getOrDefault("days_worked", 0)).intValue();
                double overtimeHours = ((Number) record.getOrDefault("overtime_hours", 0.0)).doubleValue();
                double grossIncome = ((Number) record.getOrDefault("gross_income", 0.0)).doubleValue();
                double totalDeductions = ((Number) record.getOrDefault("total_deductions", 0.0)).doubleValue();
                double netIncome = ((Number) record.getOrDefault("net_income", 0.0)).doubleValue();
                String status = "Success";
                String generatedBy = currentUser != null ? currentUser.getFullName() : "Unknown";
                
                payrollResults.add(new PayrollResult(empId, payslipNo, basicPay, daysWorked, 
                                                   overtimeHours, grossIncome, totalDeductions, 
                                                   netIncome, generatedBy, status));
            }

        } catch (Exception e) {
            log.error("Error updating payroll results table: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            if (result.getProcessedEmployees() != null) {
                for (String empId : result.getProcessedEmployees()) {
                    payrollResults.add(new PayrollResult(empId, "Success", 0.0));
                }
            }
        }
    }
    
    private void updateReportSummaryTable(PayrollSummaryReport report) {
        reportSummaries.clear();
        if (report.getDepartmentSummaries() != null) {
            report.getDepartmentSummaries().forEach(dept -> {
                reportSummaries.add(new ReportSummary(
                    dept.getDepartmentName(),
                    dept.getEmployeeCount(),
                    dept.getTotalNetPay()
                ));
            });
        }
    }
    
    private void showAlert(String title, String message) {
        UIUtils.showInfo(title, message);
    }
    
    public static class PayrollResult {
        // Basic Information
        private String employeeId;
        private String payslipNo;
        private String generatedBy;
        private String status;
        
        // Salary & Attendance
        private Double basicPay;
        private Integer daysWorked;
        private Double overtimeHours;
        private Integer lateMinutes;
        
        // Allowances
        private Double riceSubsidy;
        private Double phoneAllowance;
        private Double clothingAllowance;
        private Double totalAllowances;
        
        // Income Calculations
        private Double basicIncome;
        private Double overtimeIncome;
        private Double grossIncome;
        
        private Double sssDeduction;
        private Double philhealthDeduction;
        private Double pagibigDeduction;
        private Double taxDeduction;
        private Double lateDeduction;
        private Double totalDeductions;
        private Double netIncome;

        public PayrollResult(String employeeId, String status, Double netPay) {
            this.employeeId = employeeId;
            this.status = status;
            this.netIncome = netPay;
            this.payslipNo = "";
            this.basicPay = 0.0;
            this.daysWorked = 0;
            this.overtimeHours = 0.0;
            this.grossIncome = 0.0;
            this.totalDeductions = 0.0;
            this.generatedBy = "";
            this.lateMinutes = 0;
            this.riceSubsidy = 0.0;
            this.phoneAllowance = 0.0;
            this.clothingAllowance = 0.0;
            this.totalAllowances = 0.0;
            this.basicIncome = 0.0;
            this.overtimeIncome = 0.0;
            this.sssDeduction = 0.0;
            this.philhealthDeduction = 0.0;
            this.pagibigDeduction = 0.0;
            this.taxDeduction = 0.0;
            this.lateDeduction = 0.0;
        }
        
        public PayrollResult(String employeeId, String payslipNo, Double basicPay,
                           Integer daysWorked, Double overtimeHours, Double grossIncome, 
                           Double totalDeductions, Double netIncome, String status) {
            this.employeeId = employeeId;
            this.payslipNo = payslipNo;
            this.basicPay = basicPay;
            this.daysWorked = daysWorked;
            this.overtimeHours = overtimeHours;
            this.grossIncome = grossIncome;
            this.totalDeductions = totalDeductions;
            this.netIncome = netIncome;
            this.status = status;
            this.generatedBy = "";
            this.lateMinutes = 0;
            this.riceSubsidy = 0.0;
            this.phoneAllowance = 0.0;
            this.clothingAllowance = 0.0;
            this.totalAllowances = 0.0;
            this.basicIncome = 0.0;
            this.overtimeIncome = 0.0;
            this.sssDeduction = 0.0;
            this.philhealthDeduction = 0.0;
            this.pagibigDeduction = 0.0;
            this.taxDeduction = 0.0;
            this.lateDeduction = 0.0;
        }

        public PayrollResult(String employeeId, String payslipNo, Double basicPay,
                           Integer daysWorked, Double overtimeHours, Double grossIncome,
                           Double totalDeductions, Double netIncome, String generatedBy, String status) {
            this.employeeId = employeeId;
            this.payslipNo = payslipNo;
            this.basicPay = basicPay;
            this.daysWorked = daysWorked;
            this.overtimeHours = overtimeHours;
            this.grossIncome = grossIncome;
            this.totalDeductions = totalDeductions;
            this.netIncome = netIncome;
            this.generatedBy = generatedBy;
            this.status = status;
            this.lateMinutes = 0;
            this.riceSubsidy = 0.0;
            this.phoneAllowance = 0.0;
            this.clothingAllowance = 0.0;
            this.totalAllowances = 0.0;
            this.basicIncome = 0.0;
            this.overtimeIncome = 0.0;
            this.sssDeduction = 0.0;
            this.philhealthDeduction = 0.0;
            this.pagibigDeduction = 0.0;
            this.taxDeduction = 0.0;
            this.lateDeduction = 0.0;
        }

        public PayrollResult(String employeeId, String payslipNo, Double basicPay,
                           Integer daysWorked, Double overtimeHours, Integer lateMinutes,
                           Double riceSubsidy, Double phoneAllowance, Double clothingAllowance,
                           Double basicIncome, Double overtimeIncome, Double grossIncome,
                           Double sssDeduction, Double philhealthDeduction, Double pagibigDeduction,
                           Double taxDeduction, Double lateDeduction, Double totalDeductions,
                           Double netIncome, String generatedBy, String status) {
            this.employeeId = employeeId;
            this.payslipNo = payslipNo;
            this.basicPay = basicPay;
            this.daysWorked = daysWorked;
            this.overtimeHours = overtimeHours;
            this.lateMinutes = lateMinutes;
            this.riceSubsidy = riceSubsidy;
            this.phoneAllowance = phoneAllowance;
            this.clothingAllowance = clothingAllowance;
            this.totalAllowances = riceSubsidy + phoneAllowance + clothingAllowance;
            this.basicIncome = basicIncome;
            this.overtimeIncome = overtimeIncome;
            this.grossIncome = grossIncome;
            this.sssDeduction = sssDeduction;
            this.philhealthDeduction = philhealthDeduction;
            this.pagibigDeduction = pagibigDeduction;
            this.taxDeduction = taxDeduction;
            this.lateDeduction = lateDeduction;
            this.totalDeductions = totalDeductions;
            this.netIncome = netIncome;
            this.generatedBy = generatedBy;
            this.status = status;
        }
        
        // Getters
        public String getEmployeeId() { return employeeId; }
        public String getPayslipNo() { return payslipNo; }
        public String getGeneratedBy() { return generatedBy; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        // Salary & Attendance
        public Double getBasicPay() { return basicPay; }
        public Integer getDaysWorked() { return daysWorked; }
        public Double getOvertimeHours() { return overtimeHours; }
        public Integer getLateMinutes() { return lateMinutes; }
        
        // Allowances
        public Double getRiceSubsidy() { return riceSubsidy; }
        public Double getPhoneAllowance() { return phoneAllowance; }
        public Double getClothingAllowance() { return clothingAllowance; }
        public Double getTotalAllowances() { return totalAllowances; }
        
        // Income Calculations
        public Double getBasicIncome() { return basicIncome; }
        public Double getOvertimeIncome() { return overtimeIncome; }
        public Double getGrossIncome() { return grossIncome; }
        
        // Deductions
        public Double getSssDeduction() { return sssDeduction; }
        public Double getPhilhealthDeduction() { return philhealthDeduction; }
        public Double getPagibigDeduction() { return pagibigDeduction; }
        public Double getTaxDeduction() { return taxDeduction; }
        public Double getLateDeduction() { return lateDeduction; }
        public Double getTotalDeductions() { return totalDeductions; }
        
        // Final Amount
        public Double getNetIncome() { return netIncome; }
        
        // Backward compatibility
        public Double getAmount() { return netIncome; }
        public Double getNetPay() { return netIncome; }
        public Double getGrossPay() { return grossIncome; }
        public Double getDeductions() { return totalDeductions; }
    }
    
    public static class ReportSummary {
        private String department;
        private Integer employeeCount;
        private Double totalPay;
        
        public ReportSummary(String department, Integer employeeCount, Double totalPay) {
            this.department = department;
            this.employeeCount = employeeCount;
            this.totalPay = totalPay;
        }
        
        public String getDepartment() { return department; }
        public Integer getEmployeeCount() { return employeeCount; }
        public Double getTotalPay() { return totalPay; }
    }
}

