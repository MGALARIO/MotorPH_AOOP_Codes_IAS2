package com.motorph.payroll.javafx;

import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.service.EmployeeService;
import com.motorph.payroll.service.impl.EmployeeServiceImpl;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Text;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.Priority;

import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * Controller for Employee Profile Module
 * Displays comprehensive employee profile information
 */
public class EmployeeProfileController implements Initializable {
    
    @FXML private ScrollPane profileScrollPane;
    @FXML private VBox profileContainer;
    
    // Personal Profile Section
    @FXML private Label employeename;
    @FXML private Label input_employeeNumber;
    @FXML private Label dob1;
    @FXML private Label address;
    @FXML private Label contact_number;
    @FXML private Label position;
    @FXML private Label work_status;
    @FXML private Label supervisor;
    
    // Government Identifiers Section
    @FXML private Label tax_no;
    @FXML private Label hdmf_no;
    @FXML private Label philhealth_no;
    @FXML private Label sss_no;
    
    // Salary Profile Section
    @FXML private Label basicpay;
    @FXML private Label clo_allowance;
    @FXML private Label rice_subsidy;
    @FXML private Label ph_allowance;
    
    // Leave Credits Section
    @FXML private Label total_leave_credits;
    @FXML private Label sick_leave;
    @FXML private Label vacation_leave;
    @FXML private Label remaining_leave_credits;
    
    private final EmployeeService employeeService = new EmployeeServiceImpl();
    private User currentUser;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupProfileLayout();
    }
    
    public void setCurrentUser(User user) {
        this.currentUser = user;
        loadEmployeeProfile();
    }
    
    private void setupProfileLayout() {
        profileContainer = new VBox(16);
        profileContainer.setPadding(new Insets(24));
        profileContainer.setStyle("-fx-background-color: #f6f8fa;");
        
        VBox headerSection = createHeaderSection();
        VBox contentSection = createMainContentSection();
        
        profileContainer.getChildren().addAll(headerSection, contentSection);
        profileScrollPane.setContent(profileContainer);
        profileScrollPane.setFitToWidth(true);
        profileScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        profileScrollPane.setStyle("-fx-background: #f6f8fa; -fx-border-color: transparent;");
    }
    
    private VBox createMainContentSection() {
        VBox mainContent = new VBox(16);
        
        HBox columnsContainer = new HBox(16);
        columnsContainer.setPrefWidth(Double.MAX_VALUE);

        VBox leftColumn = new VBox(16);
        leftColumn.setMaxWidth(Double.MAX_VALUE);
        VBox rightColumn = new VBox(16);
        rightColumn.setMaxWidth(Double.MAX_VALUE);
        
        leftColumn.getChildren().addAll(
            createPersonalProfileSection(),
            createGovernmentIdentifiersSection()
        );
        
        rightColumn.getChildren().addAll(
            createSalaryProfileSection(),
            createLeaveCreditsSection()
        );
        
        HBox.setHgrow(leftColumn, Priority.ALWAYS);
        HBox.setHgrow(rightColumn, Priority.ALWAYS);
        
        columnsContainer.getChildren().addAll(leftColumn, rightColumn);
        mainContent.getChildren().add(columnsContainer);
        
        return mainContent;
    }
    
    private VBox createHeaderSection() {
        VBox headerBox = new VBox(12);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPadding(new Insets(20, 24, 20, 24));
        headerBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 6, 0, 0, 0); -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Text profileTitle = new Text("Employee Profile");
        profileTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 24));
        profileTitle.setStyle("-fx-fill: #1f2937;");
        
        employeename = new Label("Loading...");
        employeename.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 18));
        employeename.setStyle("-fx-fill: #374151;");
        
        input_employeeNumber = new Label("ID: Loading...");
        input_employeeNumber.setFont(Font.font("Segoe UI", 13));
        input_employeeNumber.setStyle("-fx-fill: #6b7280;");
        
        headerBox.getChildren().addAll(profileTitle, employeename, input_employeeNumber);
        return headerBox;
    }
    
    private VBox createPersonalProfileSection() {
        VBox sectionBox = new VBox(16);
        sectionBox.setPadding(new Insets(20));
        sectionBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 4, 0, 0, 0); -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Text sectionTitle = new Text("Personal Information");
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 16));
        sectionTitle.setStyle("-fx-fill: #1f2937;");
        
        GridPane personalGrid = new GridPane();
        personalGrid.setHgap(16);
        personalGrid.setVgap(12);
        personalGrid.setStyle("-fx-padding: 4;");
        
        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setPrefWidth(140);
        labelColumn.setMinWidth(120);
        labelColumn.setMaxWidth(160);

        ColumnConstraints valueColumn = new ColumnConstraints();
        valueColumn.setPrefWidth(280);
        valueColumn.setMinWidth(200);
        valueColumn.setMaxWidth(Double.MAX_VALUE);
        valueColumn.setHgrow(Priority.ALWAYS);

        personalGrid.getColumnConstraints().addAll(labelColumn, valueColumn);

        addField(personalGrid, 0, "Employee ID:", input_employeeNumber = new Label());
        addField(personalGrid, 1, "Date of Birth:", dob1 = new Label());
        addField(personalGrid, 2, "Address:", address = new Label());
        addField(personalGrid, 3, "Contact Number:", contact_number = new Label());
        addField(personalGrid, 4, "Position:", position = new Label());
        addField(personalGrid, 5, "Work Status:", work_status = new Label());
        addField(personalGrid, 6, "Supervisor:", supervisor = new Label());
        
        styleValueLabels(input_employeeNumber, dob1, address, contact_number, position, work_status, supervisor);
        
        sectionBox.getChildren().addAll(sectionTitle, personalGrid);
        return sectionBox;
    }
    
    private VBox createGovernmentIdentifiersSection() {
        VBox sectionBox = new VBox(16);
        sectionBox.setPadding(new Insets(20));
        sectionBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 4, 0, 0, 0); -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Text sectionTitle = new Text("Government Identifiers");
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 16));
        sectionTitle.setStyle("-fx-fill: #1f2937;");

        GridPane govGrid = new GridPane();
        govGrid.setHgap(16);
        govGrid.setVgap(12);
        govGrid.setStyle("-fx-padding: 4;");

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setPrefWidth(140);
        labelColumn.setMinWidth(120);
        labelColumn.setMaxWidth(160);

        ColumnConstraints valueColumn = new ColumnConstraints();
        valueColumn.setPrefWidth(280);
        valueColumn.setMinWidth(200);
        valueColumn.setMaxWidth(Double.MAX_VALUE);
        valueColumn.setHgrow(Priority.ALWAYS);

        govGrid.getColumnConstraints().addAll(labelColumn, valueColumn);

        addField(govGrid, 0, "Tax ID (TIN):", tax_no = new Label());
        addField(govGrid, 1, "Pag-IBIG:", hdmf_no = new Label());
        addField(govGrid, 2, "PhilHealth:", philhealth_no = new Label());
        addField(govGrid, 3, "SSS:", sss_no = new Label());

        styleValueLabels(tax_no, hdmf_no, philhealth_no, sss_no);
        
        sectionBox.getChildren().addAll(sectionTitle, govGrid);
        return sectionBox;
    }
    
    private VBox createSalaryProfileSection() {
        VBox sectionBox = new VBox(16);
        sectionBox.setPadding(new Insets(20));
        sectionBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 4, 0, 0, 0); -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Text sectionTitle = new Text("Salary Information");
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 16));
        sectionTitle.setStyle("-fx-fill: #1f2937;");

        GridPane salaryGrid = new GridPane();
        salaryGrid.setHgap(16);
        salaryGrid.setVgap(12);
        salaryGrid.setStyle("-fx-padding: 4;");

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setPrefWidth(140);
        labelColumn.setMinWidth(120);
        labelColumn.setMaxWidth(160);

        ColumnConstraints valueColumn = new ColumnConstraints();
        valueColumn.setPrefWidth(280);
        valueColumn.setMinWidth(200);
        valueColumn.setMaxWidth(Double.MAX_VALUE);
        valueColumn.setHgrow(Priority.ALWAYS);

        salaryGrid.getColumnConstraints().addAll(labelColumn, valueColumn);

        addField(salaryGrid, 0, "Basic Salary:", basicpay = new Label());
        addField(salaryGrid, 1, "Rice Subsidy:", rice_subsidy = new Label());
        addField(salaryGrid, 2, "Phone Allowance:", ph_allowance = new Label());
        addField(salaryGrid, 3, "Clothing Allowance:", clo_allowance = new Label());

        styleValueLabels(basicpay, rice_subsidy, ph_allowance, clo_allowance);
        
        sectionBox.getChildren().addAll(sectionTitle, salaryGrid);
        return sectionBox;
    }
    
    private VBox createLeaveCreditsSection() {
        VBox sectionBox = new VBox(16);
        sectionBox.setPadding(new Insets(20));
        sectionBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 4, 0, 0, 0); -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Text sectionTitle = new Text("Leave Credits");
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 16));
        sectionTitle.setStyle("-fx-fill: #1f2937;");

        GridPane leaveGrid = new GridPane();
        leaveGrid.setHgap(16);
        leaveGrid.setVgap(12);
        leaveGrid.setStyle("-fx-padding: 4;");

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setPrefWidth(140);
        labelColumn.setMinWidth(120);
        labelColumn.setMaxWidth(160);

        ColumnConstraints valueColumn = new ColumnConstraints();
        valueColumn.setPrefWidth(280);
        valueColumn.setMinWidth(200);
        valueColumn.setMaxWidth(Double.MAX_VALUE);
        valueColumn.setHgrow(Priority.ALWAYS);

        leaveGrid.getColumnConstraints().addAll(labelColumn, valueColumn);

        addField(leaveGrid, 0, "Total Leave:", total_leave_credits = new Label());
        addField(leaveGrid, 1, "Sick Leave:", sick_leave = new Label());
        addField(leaveGrid, 2, "Vacation Leave:", vacation_leave = new Label());
        addField(leaveGrid, 3, "Remaining Leave:", remaining_leave_credits = new Label());

        styleValueLabels(total_leave_credits, sick_leave, vacation_leave, remaining_leave_credits);
        
        sectionBox.getChildren().addAll(sectionTitle, leaveGrid);
        return sectionBox;
    }
    
    private void addField(GridPane grid, int row, String labelText, Label valueLabel) {
        Label fieldLabel = new Label(labelText);
        fieldLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        fieldLabel.setStyle("-fx-fill: #374151; -fx-text-fill: #374151;");
        
        valueLabel.setFont(Font.font("Segoe UI", 13));
        valueLabel.setStyle("-fx-fill: #1f2937; -fx-text-fill: #1f2937; -fx-background-color: #f9fafb; -fx-background-radius: 4; -fx-padding: 8 10 8 10; -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 4; -fx-wrap-text: true;");
        valueLabel.setPrefWidth(Double.MAX_VALUE);
        valueLabel.setMaxWidth(Double.MAX_VALUE);
        valueLabel.setMinHeight(32);
        valueLabel.setAlignment(Pos.TOP_LEFT);
        
        grid.add(fieldLabel, 0, row);
        grid.add(valueLabel, 1, row);
        
        GridPane.setValignment(fieldLabel, VPos.TOP);
        GridPane.setValignment(valueLabel, VPos.TOP);
    }
    
    private void styleValueLabels(Label... labels) {
        for (Label label : labels) {
            label.setFont(Font.font("Segoe UI", 13));
            label.setStyle("-fx-fill: #1f2937; -fx-text-fill: #1f2937; -fx-background-color: #f9fafb; -fx-background-radius: 4; -fx-padding: 8 10 8 10; -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 4; -fx-wrap-text: true;");
            label.setPrefWidth(Double.MAX_VALUE);
            label.setMaxWidth(Double.MAX_VALUE);
            label.setMinHeight(32);
            label.setAlignment(Pos.TOP_LEFT);
        }
    }
    
    private HBox createSeparator() {
        HBox separator = new HBox();
        separator.setPrefHeight(1);
        separator.setStyle("-fx-background-color: #e1e4e8; -fx-background-radius: 1;");
        return separator;
    }
    
    private void loadEmployeeProfile() {
        if (currentUser == null) {
            showError("No user logged in");
            return;
        }
        
        String employeeNumber = currentUser.getUsername();
        loadFromEmployeeTable(employeeNumber);
    }
    
    private void loadFromEmployeeTable(String employeeNumber) {
        try {
            Map<String, Object> employeeData = employeeService.getEmployeeProfile(employeeNumber);
            
            if (employeeData != null && !employeeData.isEmpty()) {
                populateEmployeeTableData(employeeData);
            } else {
                showError("Employee data not found for employee number: " + employeeNumber);
            }
            
        } catch (Exception e) {
            System.err.println("Error loading employee table data: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    private void populateEmployeeTableData(Map<String, Object> employeeData) {
        input_employeeNumber.setText(getStringSafely(employeeData, "emp_id"));
        String firstName = getStringSafely(employeeData, "first_name");
        String lastName = getStringSafely(employeeData, "last_name");
        employeename.setText(firstName + " " + lastName);
        
        String dob = getStringSafely(employeeData, "birthday");
        dob1.setText(dob.isEmpty() ? "Not specified" : dob);
        
        String streetNumber = getStringSafely(employeeData, "street_number");
        String streetName = getStringSafely(employeeData, "street_name");
        String barangay = getStringSafely(employeeData, "barangay_name");
        String city = getStringSafely(employeeData, "city");
        String province = getStringSafely(employeeData, "province");
        String postalCode = getStringSafely(employeeData, "post_code");
        
        String fullAddress = "";
        if (!streetNumber.isEmpty()) fullAddress += streetNumber + " ";
        if (!streetName.isEmpty()) fullAddress += streetName + ", ";
        if (!barangay.isEmpty()) fullAddress += barangay + ", ";
        if (!city.isEmpty()) fullAddress += city + ", ";
        if (!province.isEmpty()) fullAddress += province + " ";
        if (!postalCode.isEmpty()) fullAddress += postalCode;
        
        address.setText(fullAddress.isEmpty() ? "Not specified" : fullAddress);
        
        contact_number.setText(getStringSafely(employeeData, "phone_number"));
        position.setText(getStringSafely(employeeData, "position_name"));
        work_status.setText(getStringSafely(employeeData, "status_name"));
        String supervisorFirst = getStringSafely(employeeData, "supervisor_first_name");
        String supervisorLast = getStringSafely(employeeData, "supervisor_last_name");
        supervisor.setText((supervisorFirst + " " + supervisorLast).trim().isEmpty() ? "Not assigned" : supervisorFirst + " " + supervisorLast);
        
        rice_subsidy.setText(formatCurrency(employeeData, "rice_subsidy"));
        ph_allowance.setText(formatCurrency(employeeData, "phone_allowance"));
        clo_allowance.setText(formatCurrency(employeeData, "clothing_allowance"));
    }
    
    private void populateEmployeeTableData(ResultSet rs) throws SQLException {
        input_employeeNumber.setText(getStringSafely(rs, "emp_id"));
        String firstName = getStringSafely(rs, "first_name");
        String lastName = getStringSafely(rs, "last_name");
        employeename.setText(firstName + " " + lastName);
        
        String dob = getStringSafely(rs, "birthday");
        if (!dob.equals("Not specified")) {
            try {
                LocalDate date = LocalDate.parse(dob);
                dob1.setText(date.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
            } catch (Exception e) {
                dob1.setText(dob);
            }
        } else {
            dob1.setText("Not specified");
        }
        
        try {
            String streetNumber = getStringSafely(rs, "street_number");
            String streetName = getStringSafely(rs, "street_name");
            String barangayName = getStringSafely(rs, "barangay_name");
            String city = getStringSafely(rs, "city");
            String province = getStringSafely(rs, "province");
            String postCode = getStringSafely(rs, "post_code");
            
            if (!streetNumber.equals("Not specified") || !streetName.equals("Not specified") || 
                !barangayName.equals("Not specified") || !city.equals("Not specified")) {
                String fullAddress = formatAddress(streetNumber, streetName, barangayName, city, province, postCode);
                address.setText(fullAddress);
            } else {
                address.setText("Not available");
            }
        } catch (Exception e) {
            address.setText("Not available");
        }
        
        contact_number.setText(getStringSafely(rs, "phone_number"));
        position.setText(getStringSafely(rs, "position_name"));
        work_status.setText(getStringSafely(rs, "status_name"));
        String supervisorFirstName = getStringSafely(rs, "supervisor_first_name");
        String supervisorLastName = getStringSafely(rs, "supervisor_last_name");
        if (!supervisorFirstName.equals("Not specified") && !supervisorLastName.equals("Not specified")) {
            supervisor.setText(supervisorFirstName + " " + supervisorLastName);
        } else {
            supervisor.setText("Not specified");
        }
        
        tax_no.setText(getStringSafely(rs, "tin_number"));
        hdmf_no.setText(getStringSafely(rs, "pagibig_number"));
        philhealth_no.setText(getStringSafely(rs, "philhealth_number"));
        sss_no.setText(getStringSafely(rs, "sss_number"));
        
        try {
            basicpay.setText(formatCurrency(rs.getDouble("basic_salary")));
            clo_allowance.setText(formatCurrency(rs.getDouble("clothing_allowance")));
            rice_subsidy.setText(formatCurrency(rs.getDouble("rice_subsidy")));
            ph_allowance.setText(formatCurrency(rs.getDouble("phone_allowance")));
        } catch (SQLException e) {
            basicpay.setText("Not available");
            clo_allowance.setText("Not available");
            rice_subsidy.setText("Not available");
            ph_allowance.setText("Not available");
        }
        
        loadLeaveCredits();
    }
    
    private void loadLeaveCredits() {
        try {
            // Get real leave credits from database using service method
            String[] leaveCredits = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(currentUser.getEmployeeId());
            
            total_leave_credits.setText(leaveCredits[0]); // Total leave credits
            sick_leave.setText(leaveCredits[1]);          // Sick leave
            vacation_leave.setText(leaveCredits[2]);       // Vacation leave
            
            // Calculate remaining leave (total allocated - days used)
            // For now, show total as remaining since getEmployeeLeaveCredits returns available days
            remaining_leave_credits.setText(leaveCredits[0]);
            
        } catch (Exception e) {
            System.err.println("Error loading leave credits: " + e.getMessage());
            // Fallback to default values if database fails
            total_leave_credits.setText("Not available");
            sick_leave.setText("Not available");
            vacation_leave.setText("Not available");
            remaining_leave_credits.setText("Not available");
        }
    }
    
    private String formatAddress(String streetNumber, String streetName, String barangay, String city, String province, String postCode) {
        StringBuilder address = new StringBuilder();
        
        if (!streetNumber.equals("Not specified")) {
            address.append(streetNumber);
        }
        
        if (!streetName.equals("Not specified")) {
            if (address.length() > 0) address.append(" ");
            address.append(streetName);
        }
        
        if (!barangay.equals("Not specified")) {
            if (address.length() > 0) address.append(", ");
            address.append(barangay);
        }
        
        if (!city.equals("Not specified")) {
            if (address.length() > 0) address.append(", ");
            address.append(city);
        }
        
        if (!province.equals("Not specified")) {
            if (address.length() > 0) address.append(", ");
            address.append(province);
        }
        
        if (!postCode.equals("Not specified")) {
            if (address.length() > 0) address.append(" ");
            address.append(postCode);
        }
        
        return address.length() > 0 ? address.toString() : "Not specified";
    }
    
    private String formatCurrency(double amount) {
        if (amount == 0) {
            return "₱0.00";
        }
        return String.format("₱%,.2f", amount);
    }
    
    private String formatCurrency(Map<String, Object> data, String key) {
        try {
            Object value = data.get(key);
            if (value == null) return "₱0.00";
            return formatCurrency(((Number) value).doubleValue());
        } catch (Exception e) {
            return "₱0.00";
        }
    }
    
    private String getStringSafely(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value != null ? value.toString() : "Not specified";
    }
    
    private String getStringSafely(ResultSet rs, String columnName) throws SQLException {
        String value = rs.getString(columnName);
        return value != null ? value : "Not specified";
    }
    
    private int getIntSafely(Map<String, Object> data, String key) {
        try {
            Object value = data.get(key);
            if (value == null) return 0;
            return ((Number) value).intValue();
        } catch (Exception e) {
            return 0;
        }
    }
    
    private double getDoubleSafely(Map<String, Object> data, String key) {
        try {
            Object value = data.get(key);
            if (value == null) return 0.0;
            return ((Number) value).doubleValue();
        } catch (Exception e) {
            return 0.0;
        }
    }
    
    private java.sql.Date getDateSafely(Map<String, Object> data, String key) {
        try {
            Object value = data.get(key);
            if (value == null) return null;
            if (value instanceof java.sql.Date) {
                return (java.sql.Date) value;
            }
            return java.sql.Date.valueOf(value.toString());
        } catch (Exception e) {
            return null;
        }
    }
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("An error occurred");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
