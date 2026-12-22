package com.motorph.payroll.ui;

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
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.time.LocalDate;
import javafx.scene.control.CheckBox;
import javafx.scene.text.Text;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class EmployeeFormViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmployeeFormViews.class);

    private final BaseDashboard d;

    EmployeeFormViews(BaseDashboard d) {
        this.d = d;
    }

    void openAddEmployeeDialog(TableView<String[]> table, java.util.List<String[]> allEmployees) {
        Stage addStage = new Stage();
        addStage.initModality(Modality.APPLICATION_MODAL);
        addStage.setTitle("Add New Employee - MotorPH");
        addStage.setWidth(750);
        addStage.setHeight(830);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #f8f9fa;");
        
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        
        // Header
        Label titleLabel = new Label("Add New Employee");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        // ========== PERSONAL INFORMATION SECTION ==========
        GridPane personalGrid = new GridPane();
        personalGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        personalGrid.setHgap(15);
        personalGrid.setVgap(12);
        personalGrid.setPadding(new Insets(10));
        
        // First Name
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First name");
        addFormField(personalGrid, 0, "First Name *:", firstNameField);
        
        // Last Name
        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Last name");
        addFormField(personalGrid, 1, "Last Name *:", lastNameField);
        
        // Date of Birth - Custom date picker
        HBox dobBox = new HBox(5);
        TextField dobField = new TextField();
        dobField.setPromptText("MM/DD/YYYY");
        dobField.setEditable(false);
        dobField.setPrefWidth(150);
        Button dobPickerBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
        dobPickerBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        dobPickerBtn.setOnAction(e -> showCustomDatePicker(dobField, addStage));
        dobBox.getChildren().addAll(dobField, dobPickerBtn);
        addFormField(personalGrid, 2, "Date of Birth:", dobBox);
        
        // Gender
        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("Male", "Female", "Other");
        genderCombo.setPromptText("Select gender");
        addFormField(personalGrid, 3, "Gender:", genderCombo);
        
        // Marital Status
        ComboBox<String> maritalStatusCombo = new ComboBox<>();
        maritalStatusCombo.getItems().addAll("Single", "Married", "Single Parent");
        maritalStatusCombo.setPromptText("Select status");
        addFormField(personalGrid, 4, "Marital Status:", maritalStatusCombo);
        
        // Phone Number
        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g., 09123456789");
        addFormField(personalGrid, 5, "Phone Number *:", phoneField);
        
        // ========== EMPLOYMENT INFORMATION SECTION ==========
        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        employmentInfoGrid.setHgap(15);
        employmentInfoGrid.setVgap(12);
        employmentInfoGrid.setPadding(new Insets(10));
        
        // Hire Date - Custom date picker
        HBox hireDateBox = new HBox(5);
        TextField hireDateField = new TextField();
        hireDateField.setPromptText("MM/DD/YYYY");
        hireDateField.setEditable(false);
        hireDateField.setPrefWidth(150);
        hireDateField.setText(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        Button hireDatePickerBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
        hireDatePickerBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        hireDatePickerBtn.setOnAction(e -> showCustomDatePicker(hireDateField, addStage));
        hireDateBox.getChildren().addAll(hireDateField, hireDatePickerBtn);
        addFormField(employmentInfoGrid, 0, "Hire Date *:", hireDateBox);
        
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.getItems().addAll("Accounting", "Customer Service", "Executive Management", "Finance", "Human Resources", "IT", "Marketing", "Supply Chain & Logistics");
        deptCombo.setPromptText("Select department");
        addFormField(employmentInfoGrid, 1, "Department *:", deptCombo);
        
        ComboBox<String> positionCombo = new ComboBox<>();
        positionCombo.setPromptText("Select department first");
        positionCombo.setDisable(true);
        addFormField(employmentInfoGrid, 2, "Position *:", positionCombo);
        
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Regular", "Probationary");
        statusCombo.setValue("Probationary");
        addFormField(employmentInfoGrid, 3, "Status *:", statusCombo);
        
        ComboBox<String> supervisorCombo = new ComboBox<>();
        supervisorCombo.setPromptText("Select supervisor");
        addFormField(employmentInfoGrid, 4, "Supervisor:", supervisorCombo);
        
        // ========== ADDRESS SECTION ==========
        GridPane addressGrid = new GridPane();
        addressGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        addressGrid.setHgap(15);
        addressGrid.setVgap(12);
        addressGrid.setPadding(new Insets(10));
        
        TextField streetNumField = new TextField();
        streetNumField.setPromptText("Street number *");
        addFormField(addressGrid, 0, "Street Number *:", streetNumField);
        
        TextField streetNameField = new TextField();
        streetNameField.setPromptText("Street name *");
        addFormField(addressGrid, 1, "Street Name *:", streetNameField);
        
        TextField roomNumberField = new TextField();
        roomNumberField.setPromptText("e.g., Room 502");
        addFormField(addressGrid, 2, "Room Number:", roomNumberField);
        
        TextField floorNumberField = new TextField();
        floorNumberField.setPromptText("e.g., 5th Floor");
        addFormField(addressGrid, 3, "Floor Number:", floorNumberField);
        
        TextField buildingNameField = new TextField();
        buildingNameField.setPromptText("e.g., Palm Village Condos");
        addFormField(addressGrid, 4, "Building Name:", buildingNameField);
        
        TextField barangayField = new TextField();
        barangayField.setPromptText("Barangay *");
        addFormField(addressGrid, 5, "Barangay *:", barangayField);
        
        TextField cityField = new TextField();
        cityField.setPromptText("City *");
        addFormField(addressGrid, 6, "City *:", cityField);
        
        TextField provinceField = new TextField();
        provinceField.setPromptText("Province *");
        addFormField(addressGrid, 7, "Province *:", provinceField);
        
        TextField postalCodeField = new TextField();
        postalCodeField.setPromptText("Postal code *");
        addFormField(addressGrid, 8, "Postal Code *:", postalCodeField);
        
        // Position data mapped by department
        java.util.Map<String, java.util.List<String>> positionsByDept = new java.util.HashMap<>();
        positionsByDept.put("Executive Management", java.util.Arrays.asList("Chief Executive Officer", "Chief Operating Officer", "Chief Finance Officer", "Chief Marketing Officer"));
        positionsByDept.put("IT", java.util.Arrays.asList("IT Operations and Systems", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Accounting", java.util.Arrays.asList("Accounting Head", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Finance", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Marketing", java.util.Arrays.asList("Sales & Marketing", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Human Resources", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Supply Chain & Logistics", java.util.Arrays.asList("Supply Chain and Logistics", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Customer Service", java.util.Arrays.asList("Customer Service and Relations", "Manager", "Team Leader", "Rank and File"));
        
        // Load supervisors from database with their emp_id - for Add Employee dialog
        java.util.Map<String, java.util.List<String>> supervisorsByDept = new java.util.HashMap<>();
        java.util.Map<String, Integer> supervisorIdMap = new java.util.HashMap<>(); // Maps "Name" to emp_id
        
        for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisors()) {
            String dept = row[2], name = row[1];
            supervisorsByDept.computeIfAbsent(dept, k -> new java.util.ArrayList<>()).add(name);
            supervisorIdMap.put(name, Integer.parseInt(row[0]));
        }
        
        // Update supervisor dropdown when department changes - always fetch fresh from database
        deptCombo.setOnAction(e -> {
            String selectedDept = deptCombo.getValue();
            
            // Update position dropdown based on department
            positionCombo.getItems().clear();
            if (selectedDept != null && positionsByDept.containsKey(selectedDept)) {
                positionCombo.getItems().addAll(positionsByDept.get(selectedDept));
                positionCombo.setDisable(false);
            }
            
            // Always populate supervisor dropdown fresh from database
            supervisorCombo.getItems().clear();
            supervisorCombo.setValue(null);
            supervisorCombo.setDisable(false);
            supervisorCombo.setPromptText("Select supervisor");
            
            if (selectedDept != null) {
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selectedDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });
        
        // Handle position changes - clear supervisor for top-level positions, reload for others
        positionCombo.setOnAction(e -> {
            String selectedPosition = positionCombo.getValue();
            String selectedDept = deptCombo.getValue();
            
            if (selectedPosition != null && isTopLevelPosition(selectedPosition)) {
                // Top-level positions have no direct supervisor
                supervisorCombo.getItems().clear();
                supervisorCombo.setValue(null);
                supervisorCombo.setDisable(true);
                supervisorCombo.setPromptText("N/A - Top Level Position");
            } else if (selectedDept != null) {
                // Re-enable supervisor dropdown and reload fresh from database
                supervisorCombo.setDisable(false);
                supervisorCombo.setPromptText("Select supervisor");
                supervisorCombo.getItems().clear();
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selectedDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });
        
        // ========== GOVERNMENT IDs SECTION ==========
        GridPane govGrid = new GridPane();
        govGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        govGrid.setHgap(15);
        govGrid.setVgap(12);
        govGrid.setPadding(new Insets(10));
        
        // SSS Number with checkbox
        Label sssLabel = new Label("SSS Number:");
        sssLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField sssField = new TextField();
        sssField.setPromptText("XX-XXXXXXX-X");
        sssField.setPrefWidth(200);
        sssField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addSSS_Mask(sssField);
        CheckBox sssToFollow = new CheckBox("To Follow");
        sssToFollow.setFont(Font.font("Segoe UI", 12));
        sssToFollow.setOnAction(e -> {
            sssField.setDisable(sssToFollow.isSelected());
            if (sssToFollow.isSelected()) {
                sssField.clear();
                sssField.setPromptText("To be acquired");
            } else {
                sssField.setPromptText("XX-XXXXXXX-X");
            }
        });
        govGrid.add(sssLabel, 0, 0);
        govGrid.add(sssField, 1, 0);
        govGrid.add(sssToFollow, 2, 0);
        
        // PhilHealth Number with checkbox
        Label philLabel = new Label("PhilHealth Number:");
        philLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField philhealthField = new TextField();
        philhealthField.setPromptText("XX-XXXXXXXXX-X");
        philhealthField.setPrefWidth(200);
        philhealthField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addPhilHealth_Mask(philhealthField);
        CheckBox philToFollow = new CheckBox("To Follow");
        philToFollow.setFont(Font.font("Segoe UI", 12));
        philToFollow.setOnAction(e -> {
            philhealthField.setDisable(philToFollow.isSelected());
            if (philToFollow.isSelected()) {
                philhealthField.clear();
                philhealthField.setPromptText("To be acquired");
            } else {
                philhealthField.setPromptText("XX-XXXXXXXXX-X");
            }
        });
        govGrid.add(philLabel, 0, 1);
        govGrid.add(philhealthField, 1, 1);
        govGrid.add(philToFollow, 2, 1);
        
        // Pag-IBIG Number with checkbox
        Label pagibigLabel = new Label("Pag-IBIG Number:");
        pagibigLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField pagibigField = new TextField();
        pagibigField.setPromptText("XXXX-XXXX-XXXX");
        pagibigField.setPrefWidth(200);
        pagibigField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addPagIBIG_Mask(pagibigField);
        CheckBox pagibigToFollow = new CheckBox("To Follow");
        pagibigToFollow.setFont(Font.font("Segoe UI", 12));
        pagibigToFollow.setOnAction(e -> {
            pagibigField.setDisable(pagibigToFollow.isSelected());
            if (pagibigToFollow.isSelected()) {
                pagibigField.clear();
                pagibigField.setPromptText("To be acquired");
            } else {
                pagibigField.setPromptText("XXXX-XXXX-XXXX");
            }
        });
        govGrid.add(pagibigLabel, 0, 2);
        govGrid.add(pagibigField, 1, 2);
        govGrid.add(pagibigToFollow, 2, 2);
        
        // TIN Number with checkbox
        Label tinLabel = new Label("TIN Number:");
        tinLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField tinField = new TextField();
        tinField.setPromptText("XXX-XXX-XXX-XXX");
        tinField.setPrefWidth(200);
        tinField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addTIN_Mask(tinField);
        CheckBox tinToFollow = new CheckBox("To Follow");
        tinToFollow.setFont(Font.font("Segoe UI", 12));
        tinToFollow.setOnAction(e -> {
            tinField.setDisable(tinToFollow.isSelected());
            if (tinToFollow.isSelected()) {
                tinField.clear();
                tinField.setPromptText("To be acquired");
            } else {
                tinField.setPromptText("XXX-XXX-XXX-XXX");
            }
        });
        govGrid.add(tinLabel, 0, 3);
        govGrid.add(tinField, 1, 3);
        govGrid.add(tinToFollow, 2, 3);
        
        // ========== COMPENSATION SECTION ==========
        GridPane compGrid = new GridPane();
        compGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        compGrid.setHgap(15);
        compGrid.setVgap(12);
        compGrid.setPadding(new Insets(10));
        
        TextField basicSalaryField = new TextField();
        basicSalaryField.setPromptText("e.g., 50000");
        addFormField(compGrid, 0, "Basic Salary *:", basicSalaryField);
        
        TextField riceSubsidyField = new TextField();
        riceSubsidyField.setPromptText("e.g., 1500");
        addFormField(compGrid, 1, "Rice Subsidy *:", riceSubsidyField);
        
        TextField phoneAllowanceField = new TextField();
        phoneAllowanceField.setPromptText("e.g., 500");
        addFormField(compGrid, 2, "Phone Allowance *:", phoneAllowanceField);
        
        TextField clothingAllowanceField = new TextField();
        clothingAllowanceField.setPromptText("e.g., 1000");
        addFormField(compGrid, 3, "Clothing Allowance *:", clothingAllowanceField);
        
        // Apply shared input filters to all fields
        setupEmployeeFieldInputFilters(phoneField, basicSalaryField, riceSubsidyField, phoneAllowanceField, clothingAllowanceField);
        
        // ========== BUTTONS ==========
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));
        
        Button saveBtn = new Button("Add Employee");
        saveBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 5;");
        
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 12 35; -fx-background-radius: 5;");
        cancelBtn.setOnAction(e -> addStage.close());
                // Save action with validation and database insertion
        saveBtn.setOnAction(e -> {
            com.motorph.payroll.service.DashboardDataService.fixPositionNameRankFile();
            
            // Validate required fields
            StringBuilder errors = new StringBuilder();
            
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String email = ""; // Will be auto-generated
            
            int nextEmpId = com.motorph.payroll.service.DashboardDataService.generateNextEmployeeId();
            email = nextEmpId + "@motorph.com";
            
            String city = cityField.getText().trim();
            String position = positionCombo.getValue();
            String department = deptCombo.getValue();
            String basicSalary = basicSalaryField.getText().trim();
            String gender = genderCombo.getValue();
            
            // Use shared validation method
            String streetNumber = streetNumField.getText().trim();
            String streetName = streetNameField.getText().trim();
            String barangay = barangayField.getText().trim();
            String province = provinceField.getText().trim();
            String postalCode = postalCodeField.getText().trim();
            String phoneNumber = phoneField.getText().trim();
            String riceSubsidy = riceSubsidyField.getText().trim();
            String phoneAllowance = phoneAllowanceField.getText().trim();
            String clothingAllowance = clothingAllowanceField.getText().trim();
            
            StringBuilder validationErrors = validateEmployeeData(
                firstName, lastName, email,
                streetNumber, streetName, barangay, city, province, postalCode,
                phoneNumber, position, department, null, // status is null for ADD dialog
                basicSalary, riceSubsidy, phoneAllowance, clothingAllowance,
                false, false // validateEmailFormat=false (auto-generated), validateStatus=false (no status in ADD)
            );
            
            // Add gender validation (specific to ADD dialog)
            if (gender == null) validationErrors.append("- Gender is required\n");
            
            // Combine with existing errors
            errors.append(validationErrors);
            
            
            // Government ID format validation (only if not "To Follow")
            if (!sssToFollow.isSelected() && !sssField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidSSS(sssField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getSSSErrorMessage()).append("\n");
                }
            }
            
            if (!philToFollow.isSelected() && !philhealthField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPhilHealth(philhealthField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPhilHealthErrorMessage()).append("\n");
                }
            }
            
            if (!pagibigToFollow.isSelected() && !pagibigField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPagIBIG(pagibigField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPagIBIGErrorMessage()).append("\n");
                }
            }
            
            if (!tinToFollow.isSelected() && !tinField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidTIN(tinField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getTINErrorMessage()).append("\n");
                }
            }
            
            if (errors.length() > 0) {
                d.showAlert("Validation Error", "Please correct the following:\n\n" + errors.toString());
                return;
            }
            
            // Save to database via service layer
            try {
                Integer supervisorId = null;
                String supervisorValue = supervisorCombo.getValue();
                if (supervisorValue != null && !supervisorValue.isEmpty())
                    supervisorId = supervisorIdMap.get(supervisorValue);
                String birthdayStr = null;
                if (dobField.getText() != null && !dobField.getText().isEmpty()) {
                    try { birthdayStr = java.time.LocalDate.parse(dobField.getText(),
                        java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")).toString();
                    } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); }
                }
                String hireDateStr = (hireDateField.getText() != null && !hireDateField.getText().isEmpty())
                    ? java.time.LocalDate.parse(hireDateField.getText(),
                        java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")).toString()
                    : java.time.LocalDate.now().toString();
                java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
                data.put("empId", nextEmpId);
                data.put("firstName", firstName);  data.put("lastName", lastName);
                data.put("birthday", birthdayStr); data.put("phone", phoneField.getText().trim());
                data.put("email", email);           data.put("hireDate", hireDateStr);
                data.put("position", position);     data.put("department", department);
                data.put("status", statusCombo.getValue()); data.put("gender", gender);
                data.put("maritalStatus", maritalStatusCombo.getValue());
                data.put("supervisorId", supervisorId);
                data.put("basicSalary",       basicSalary.isEmpty() ? 0.0 : Double.parseDouble(basicSalary));
                data.put("riceSubsidy",       riceSubsidyField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(riceSubsidyField.getText().trim()));
                data.put("phoneAllowance",    phoneAllowanceField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(phoneAllowanceField.getText().trim()));
                data.put("clothingAllowance", clothingAllowanceField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(clothingAllowanceField.getText().trim()));
                data.put("roomNumber", roomNumberField.getText().trim()); data.put("floorNumber", floorNumberField.getText().trim());
                data.put("buildingName", buildingNameField.getText().trim()); data.put("streetNum", streetNumField.getText().trim());
                data.put("streetName", streetNameField.getText().trim()); data.put("barangay", barangayField.getText().trim());
                data.put("city", city); data.put("province", provinceField.getText().trim()); data.put("postalCode", postalCodeField.getText().trim());
                data.put("sss",        sssToFollow.isSelected()     ? null : sssField.getText().trim());
                data.put("philhealth", philToFollow.isSelected()    ? null : philhealthField.getText().trim());
                data.put("pagibig",    pagibigToFollow.isSelected() ? null : pagibigField.getText().trim());
                data.put("tin",        tinToFollow.isSelected()     ? null : tinField.getText().trim());
                int empId = com.motorph.payroll.service.DashboardDataService.saveNewEmployee(data);
                if (empId < 0) throw new Exception("Service returned error");
                if ("Regular".equalsIgnoreCase(statusCombo.getValue())) {
                    com.motorph.payroll.service.DashboardDataService.seedLeaveBalancesForEmployee(String.valueOf(empId));
                }
                String fullName = firstName + " " + lastName;
                String supervisorName = supervisorCombo.getValue() != null ? supervisorCombo.getValue() : "";
                String newHireDate = hireDateField.getText() != null ? hireDateField.getText() : "";
                String[] newEmployee = new String[]{
                    String.valueOf(empId), fullName, position, department,
                    statusCombo.getValue(), supervisorName, newHireDate, ""
                };
                table.getItems().add(0, newEmployee);
                if (allEmployees != null) allEmployees.add(0, newEmployee);
                d.showAlert("Success", "Employee ID " + empId + " has been added successfully!");
                addStage.close();
                
            } catch (Exception ex) {
                String errorMsg = "Could not save employee: " + ex.getMessage();
                if (ex.getCause() != null) {
                    errorMsg += "\nCaused by: " + ex.getCause().getMessage();
                }
                d.showAlert("Database Error", errorMsg);
                log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            }
        });
        
        buttonBox.getChildren().addAll(cancelBtn, saveBtn);
        
        // Add all sections to layout
        layout.getChildren().addAll(
            titleLabel,
            personalGrid,
            employmentInfoGrid,
            addressGrid,
            govGrid,
            compGrid,
            buttonBox
        );
        
        scrollPane.setContent(layout);
        
        Scene scene = new Scene(scrollPane);
        addStage.setScene(scene);
        addStage.show();
    }

    void openUpdateEmployeeDialog(String[] employee, TableView<String[]> table, java.util.List<String[]> allEmployees) {
        String employeeId = employee[0];
        
        Stage updateStage = new Stage();
        updateStage.initModality(Modality.APPLICATION_MODAL);
        updateStage.setTitle("Update Employee - " + employeeId + " - MotorPH");
        updateStage.setWidth(750);
        updateStage.setHeight(830);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #f8f9fa;");
        
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        
        // Header
        Label titleLabel = new Label("Update Employee");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        // ========== PERSONAL INFORMATION SECTION ==========
        GridPane personalGrid = new GridPane();
        personalGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        personalGrid.setHgap(15);
        personalGrid.setVgap(12);
        personalGrid.setPadding(new Insets(10));
        
        TextField empIdField = new TextField(employeeId);
        empIdField.setEditable(false);
        empIdField.setStyle("-fx-background-color: #e9ecef;");
        addFormField(personalGrid, 0, "Employee ID:", empIdField);
        
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First name");
        addFormField(personalGrid, 1, "First Name *:", firstNameField);
        
        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Last name");
        addFormField(personalGrid, 2, "Last Name *:", lastNameField);
        
        // Date of Birth - Custom date picker
        HBox dobBox = new HBox(5);
        TextField dobField = new TextField();
        dobField.setPromptText("MM/DD/YYYY");
        dobField.setEditable(false);
        dobField.setPrefWidth(150);
        Button dobPickerBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
        dobPickerBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        dobPickerBtn.setOnAction(e -> showCustomDatePicker(dobField, updateStage));
        dobBox.getChildren().addAll(dobField, dobPickerBtn);
        addFormField(personalGrid, 3, "Date of Birth:", dobBox);
        
        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("Male", "Female", "Other");
        genderCombo.setPromptText("Select gender");
        addFormField(personalGrid, 4, "Gender:", genderCombo);
        
        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g., 09123456789");
        addFormField(personalGrid, 5, "Phone Number *:", phoneField);
        
        TextField emailField = new TextField();
        emailField.setPromptText("e.g., employee@motorph.com");
        emailField.setEditable(false);
        emailField.setStyle("-fx-background-color: #e9ecef;");
        addFormField(personalGrid, 6, "Email *:", emailField);
        
        // ========== ADDRESS SECTION ==========
        GridPane addressGrid = new GridPane();
        addressGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        addressGrid.setHgap(15);
        addressGrid.setVgap(12);
        addressGrid.setPadding(new Insets(10));
        
        TextField streetNumField = new TextField();
        streetNumField.setPromptText("Street number *");
        addFormField(addressGrid, 0, "Street Number *:", streetNumField);
        
        TextField streetNameField = new TextField();
        streetNameField.setPromptText("Street name *");
        addFormField(addressGrid, 1, "Street Name *:", streetNameField);
        
        TextField roomNumberField = new TextField();
        roomNumberField.setPromptText("e.g., Room 502");
        addFormField(addressGrid, 2, "Room Number:", roomNumberField);
        
        TextField floorNumberField = new TextField();
        floorNumberField.setPromptText("e.g., 5th Floor");
        addFormField(addressGrid, 3, "Floor Number:", floorNumberField);
        
        TextField buildingNameField = new TextField();
        buildingNameField.setPromptText("e.g., Palm Village Condos");
        addFormField(addressGrid, 4, "Building Name:", buildingNameField);
        
        TextField barangayField = new TextField();
        barangayField.setPromptText("Barangay *");
        addFormField(addressGrid, 5, "Barangay *:", barangayField);
        
        TextField cityField = new TextField();
        cityField.setPromptText("City *");
        addFormField(addressGrid, 6, "City *:", cityField);
        
        TextField provinceField = new TextField();
        provinceField.setPromptText("Province *");
        addFormField(addressGrid, 7, "Province *:", provinceField);
        
        TextField postalCodeField = new TextField();
        postalCodeField.setPromptText("Postal code *");
        addFormField(addressGrid, 8, "Postal Code *:", postalCodeField);
        
        // ========== EMPLOYMENT INFORMATION SECTION ==========
        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        employmentInfoGrid.setHgap(15);
        employmentInfoGrid.setVgap(12);
        employmentInfoGrid.setPadding(new Insets(10));
        
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.getItems().addAll("Accounting", "Customer Service", "Executive Management", "Finance", "Human Resources", "IT", "Marketing", "Supply Chain & Logistics");
        deptCombo.setPromptText("Select department");
        addFormField(employmentInfoGrid, 0, "Department *:", deptCombo);
        
        ComboBox<String> positionCombo = new ComboBox<>();
        positionCombo.setPromptText("Select department first");
        positionCombo.setDisable(true);
        addFormField(employmentInfoGrid, 1, "Position *:", positionCombo);
        
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Regular", "Probationary");
        statusCombo.setPromptText("Select status");
        addFormField(employmentInfoGrid, 2, "Status *:", statusCombo);
        
        ComboBox<String> supervisorCombo = new ComboBox<>();
        supervisorCombo.setPromptText("Select supervisor");
        addFormField(employmentInfoGrid, 3, "Supervisor Name:", supervisorCombo);
        
        // Load supervisors via service layer - for Update Employee dialog
        java.util.Map<String, java.util.List<String>> supervisorsByDept = new java.util.HashMap<>();
        java.util.Map<String, Integer> supervisorIdMap = new java.util.HashMap<>();
        for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisors()) {
            String dept = row[2], name = row[1];
            supervisorsByDept.computeIfAbsent(dept, k -> new java.util.ArrayList<>()).add(name);
            supervisorIdMap.put(name, Integer.parseInt(row[0]));
        }
        
        // Position data mapped by department
        java.util.Map<String, java.util.List<String>> positionsByDept = new java.util.HashMap<>();
        positionsByDept.put("Executive Management", java.util.Arrays.asList("Chief Executive Officer", "Chief Operating Officer", "Chief Finance Officer", "Chief Marketing Officer"));
        positionsByDept.put("IT", java.util.Arrays.asList("IT Operations and Systems", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Accounting", java.util.Arrays.asList("Accounting Head", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Finance", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Marketing", java.util.Arrays.asList("Sales & Marketing", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Human Resources", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Supply Chain & Logistics", java.util.Arrays.asList("Supply Chain and Logistics", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Customer Service", java.util.Arrays.asList("Customer Service and Relations", "Manager", "Team Leader", "Rank and File"));
        
        deptCombo.setOnAction(e -> {
            String selDept = deptCombo.getValue();
            positionCombo.getItems().clear();
            if (selDept != null && positionsByDept.containsKey(selDept)) {
                positionCombo.getItems().addAll(positionsByDept.get(selDept));
                positionCombo.setDisable(false);
            }
            supervisorCombo.getItems().clear();
            supervisorCombo.setValue(null);
            supervisorCombo.setDisable(false);
            supervisorCombo.setPromptText("Select supervisor");
            if (selDept != null) {
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });

        positionCombo.setOnAction(e -> {
            String selPos  = positionCombo.getValue();
            String selDept = deptCombo.getValue();
            if (selPos != null && isTopLevelPosition(selPos)) {
                supervisorCombo.getItems().clear();
                supervisorCombo.setValue(null);
                supervisorCombo.setDisable(true);
                supervisorCombo.setPromptText("N/A - Top Level Position");
            } else if (selDept != null) {
                supervisorCombo.setDisable(false);
                supervisorCombo.setPromptText("Select supervisor");
                supervisorCombo.getItems().clear();
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });

        // ========== COMPENSATION SECTION ==========
        GridPane compGrid = new GridPane();
        compGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        compGrid.setHgap(15);
        compGrid.setVgap(12);
        compGrid.setPadding(new Insets(10));
        
        TextField basicSalaryField = new TextField();
        basicSalaryField.setPromptText("e.g., 50000");
        addFormField(compGrid, 0, "Basic Salary *:", basicSalaryField);
        
        TextField riceSubsidyField = new TextField();
        riceSubsidyField.setPromptText("e.g., 1500");
        addFormField(compGrid, 1, "Rice Subsidy *:", riceSubsidyField);
        
        TextField phoneAllowanceField = new TextField();
        phoneAllowanceField.setPromptText("e.g., 500");
        addFormField(compGrid, 2, "Phone Allowance *:", phoneAllowanceField);
        
        TextField clothingAllowanceField = new TextField();
        clothingAllowanceField.setPromptText("e.g., 1000");
        addFormField(compGrid, 3, "Clothing Allowance *:", clothingAllowanceField);
        
        // Apply shared input filters to all fields
        setupEmployeeFieldInputFilters(phoneField, basicSalaryField, riceSubsidyField, phoneAllowanceField, clothingAllowanceField);
        
        // ========== GOVERNMENT IDs SECTION ==========
        GridPane govGrid = new GridPane();
        govGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        govGrid.setHgap(15);
        govGrid.setVgap(12);
        govGrid.setPadding(new Insets(10));
        
        // SSS Number with checkbox
        Label sssLabel = new Label("SSS Number:");
        sssLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField sssField = new TextField();
        sssField.setPromptText("XX-XXXXXXX-X");
        sssField.setPrefWidth(200);
        sssField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox sssToFollow = new CheckBox("To Follow");
        sssToFollow.setFont(Font.font("Segoe UI", 12));
        sssToFollow.setOnAction(e -> {
            sssField.setDisable(sssToFollow.isSelected());
            if (sssToFollow.isSelected()) {
                sssField.clear();
                sssField.setPromptText("To be acquired");
            } else {
                sssField.setPromptText("XX-XXXXXXX-X");
            }
        });
        govGrid.add(sssLabel, 0, 0);
        govGrid.add(sssField, 1, 0);
        govGrid.add(sssToFollow, 2, 0);
        
        // PhilHealth Number with checkbox
        Label philLabel = new Label("PhilHealth Number:");
        philLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField philhealthField = new TextField();
        philhealthField.setPromptText("XX-XXXXXXXXX-X");
        philhealthField.setPrefWidth(200);
        philhealthField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox philToFollow = new CheckBox("To Follow");
        philToFollow.setFont(Font.font("Segoe UI", 12));
        philToFollow.setOnAction(e -> {
            philhealthField.setDisable(philToFollow.isSelected());
            if (philToFollow.isSelected()) {
                philhealthField.clear();
                philhealthField.setPromptText("To be acquired");
            } else {
                philhealthField.setPromptText("XX-XXXXXXXXX-X");
            }
        });
        govGrid.add(philLabel, 0, 1);
        govGrid.add(philhealthField, 1, 1);
        govGrid.add(philToFollow, 2, 1);
        
        // Pag-IBIG Number with checkbox
        Label pagibigLabel = new Label("Pag-IBIG Number:");
        pagibigLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField pagibigField = new TextField();
        pagibigField.setPromptText("XXXX-XXXX-XXXX");
        pagibigField.setPrefWidth(200);
        pagibigField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox pagibigToFollow = new CheckBox("To Follow");
        pagibigToFollow.setFont(Font.font("Segoe UI", 12));
        pagibigToFollow.setOnAction(e -> {
            pagibigField.setDisable(pagibigToFollow.isSelected());
            if (pagibigToFollow.isSelected()) {
                pagibigField.clear();
                pagibigField.setPromptText("To be acquired");
            } else {
                pagibigField.setPromptText("XXXX-XXXX-XXXX");
            }
        });
        govGrid.add(pagibigLabel, 0, 2);
        govGrid.add(pagibigField, 1, 2);
        govGrid.add(pagibigToFollow, 2, 2);
        
        // TIN Number with checkbox
        Label tinLabel = new Label("TIN Number:");
        tinLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField tinField = new TextField();
        tinField.setPromptText("XXX-XXX-XXX-XXX");
        tinField.setPrefWidth(200);
        tinField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox tinToFollow = new CheckBox("To Follow");
        tinToFollow.setFont(Font.font("Segoe UI", 12));
        tinToFollow.setOnAction(e -> {
            tinField.setDisable(tinToFollow.isSelected());
            if (tinToFollow.isSelected()) {
                tinField.clear();
                tinField.setPromptText("To be acquired");
            } else {
                tinField.setPromptText("XXX-XXX-XXX-XXX");
            }
        });
        com.motorph.payroll.util.InputMaskUtil.addSSS_Mask(sssField);
        com.motorph.payroll.util.InputMaskUtil.addPhilHealth_Mask(philhealthField);
        com.motorph.payroll.util.InputMaskUtil.addPagIBIG_Mask(pagibigField);
        com.motorph.payroll.util.InputMaskUtil.addTIN_Mask(tinField);
        govGrid.add(tinLabel, 0, 3);
        govGrid.add(tinField, 1, 3);
        govGrid.add(tinToFollow, 2, 3);
        
        // Load employee data via service layer
        try {
            java.util.Map<String, String> ed = com.motorph.payroll.service.DashboardDataService.getEmployeeFormDetails(employeeId);
            if (!ed.isEmpty()) {
                firstNameField.setText(ed.getOrDefault("firstName", ""));
                lastNameField.setText(ed.getOrDefault("lastName", ""));
                phoneField.setText(ed.getOrDefault("phone", ""));
                String empEmail = ed.get("email");
                emailField.setText(empEmail != null && !empEmail.isEmpty() ? empEmail : employeeId + "@motorph.com");
                String birthday = ed.get("birthday");
                if (birthday != null && !birthday.isEmpty()) {
                    try {
                        dobField.setText(java.time.LocalDate.parse(birthday)
                            .format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
                    } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); }
                }
                positionCombo.setValue(ed.getOrDefault("position", ""));
                deptCombo.setValue(ed.getOrDefault("department", ""));
                statusCombo.setValue(ed.getOrDefault("status", ""));
                String gender = ed.get("gender");
                if (gender != null && !gender.isEmpty()) genderCombo.setValue(gender);
                String supName = ed.get("supervisorName");
                String supIdStr = ed.get("supervisorId");
                if (supName != null && supIdStr != null) {
                    supervisorCombo.setValue(supName);
                    try { supervisorIdMap.put(supName, Integer.parseInt(supIdStr)); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); }
                }
                String bs = ed.get("basicSalary"); if (bs != null && !bs.isEmpty()) { try { basicSalaryField.setText(String.valueOf((int)Double.parseDouble(bs))); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); } }
                String rs2 = ed.get("riceSubsidy"); if (rs2 != null && !rs2.isEmpty()) { try { riceSubsidyField.setText(String.valueOf((int)Double.parseDouble(rs2))); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); } }
                String pa = ed.get("phoneAllowance"); if (pa != null && !pa.isEmpty()) { try { phoneAllowanceField.setText(String.valueOf((int)Double.parseDouble(pa))); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); } }
                String ca = ed.get("clothingAllowance"); if (ca != null && !ca.isEmpty()) { try { clothingAllowanceField.setText(String.valueOf((int)Double.parseDouble(ca))); } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); } }
                streetNumField.setText(ed.getOrDefault("streetNum", ""));    streetNameField.setText(ed.getOrDefault("streetName", ""));
                roomNumberField.setText(ed.getOrDefault("roomNumber", ""));   floorNumberField.setText(ed.getOrDefault("floorNumber", ""));
                buildingNameField.setText(ed.getOrDefault("buildingName", "")); barangayField.setText(ed.getOrDefault("barangay", ""));
                cityField.setText(ed.getOrDefault("city", ""));              provinceField.setText(ed.getOrDefault("province", ""));
                postalCodeField.setText(ed.getOrDefault("postalCode", ""));
                    
                String sssNum = ed.get("sss");
                    if (sssNum != null && !sssNum.isEmpty()) {
                        sssField.setText(sssNum);
                        sssToFollow.setSelected(false);
                    } else {
                        sssField.setDisable(true);
                        sssField.setPromptText("To be acquired");
                        sssToFollow.setSelected(true);
                    }
                    String philNum = ed.get("philhealth");
                    if (philNum != null && !philNum.isEmpty()) {
                        philhealthField.setText(philNum);
                        philToFollow.setSelected(false);
                    } else {
                        philhealthField.setDisable(true);
                        philhealthField.setPromptText("To be acquired");
                        philToFollow.setSelected(true);
                    }
                    
                String pagibigNum = ed.get("pagibig");
                    if (pagibigNum != null && !pagibigNum.isEmpty()) {
                        pagibigField.setText(pagibigNum);
                        pagibigToFollow.setSelected(false);
                    } else {
                        pagibigField.setDisable(true);
                        pagibigField.setPromptText("To be acquired");
                        pagibigToFollow.setSelected(true);
                    }
                String tinNum = ed.get("tin");
                    if (tinNum != null && !tinNum.isEmpty()) {
                        tinField.setText(tinNum);
                        tinToFollow.setSelected(false);
                    } else {
                        tinField.setDisable(true);
                        tinField.setPromptText("To be acquired");
                        tinToFollow.setSelected(true);
                    }
            }
        } catch (Exception ex) {
            log.error("Error loading employee data: " + ex.getMessage());
        }
        
        // ========== BUTTONS ==========
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));
        
        Button saveBtn = new Button("Save Changes");
        saveBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 5;");
        
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 12 35; -fx-background-radius: 5;");
        cancelBtn.setOnAction(e -> updateStage.close());
        
        saveBtn.setOnAction(e -> {
            StringBuilder errors = new StringBuilder();
            
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String email = emailField.getText().trim();
            String city = cityField.getText().trim();
            String position = positionCombo.getValue();
            String department = deptCombo.getValue();
            String basicSalary = basicSalaryField.getText().trim();
            
            // Use shared validation method
            String streetNumber = streetNumField.getText().trim();
            String streetName = streetNameField.getText().trim();
            String barangay = barangayField.getText().trim();
            String province = provinceField.getText().trim();
            String postalCode = postalCodeField.getText().trim();
            String phoneNumber = phoneField.getText().trim();
            String riceSubsidy = riceSubsidyField.getText().trim();
            String phoneAllowance = phoneAllowanceField.getText().trim();
            String clothingAllowance = clothingAllowanceField.getText().trim();
            String status = statusCombo.getValue();
            
            StringBuilder validationErrors = validateEmployeeData(
                firstName, lastName, email,
                streetNumber, streetName, barangay, city, province, postalCode,
                phoneNumber, position, department, status,
                basicSalary, riceSubsidy, phoneAllowance, clothingAllowance,
                true, true // validateEmailFormat=true (existing email), validateStatus=true (status field exists)
            );
            
            // Add email required validation (specific to UPDATE dialog)
            if (email.isEmpty()) validationErrors.insert(0, "- Email is required\n");
            
            // Combine with existing errors
            errors.append(validationErrors);
            
            // Government ID format validation (only if not "To Follow")
            if (!sssToFollow.isSelected() && !sssField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidSSS(sssField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getSSSErrorMessage()).append("\n");
                }
            }
            
            if (!philToFollow.isSelected() && !philhealthField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPhilHealth(philhealthField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPhilHealthErrorMessage()).append("\n");
                }
            }
            
            if (!pagibigToFollow.isSelected() && !pagibigField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPagIBIG(pagibigField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPagIBIGErrorMessage()).append("\n");
                }
            }
            
            if (!tinToFollow.isSelected() && !tinField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidTIN(tinField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getTINErrorMessage()).append("\n");
                }
            }

            if (errors.length() > 0) {
                d.showAlert("Validation Error", "Please correct the following:\n\n" + errors.toString());
                return;
            }
            
            // Update the employee data in table (move to top)
            String fullName = firstName + " " + lastName;
            // Must match getAllEmployeesForManagement() 8-column format:
            // [0]empId [1]fullName [2]position [3]department [4]status [5]supervisor [6]hireDate [7]maritalStatus
            String[] updatedEmployee = new String[]{
                employeeId, fullName, position, department, statusCombo.getValue(),
                supervisorCombo.getValue() != null ? supervisorCombo.getValue() : (employee.length > 5 ? employee[5] : ""),
                employee.length > 6 ? employee[6] : "",   // hireDate (not editable in this dialog)
                employee.length > 7 ? employee[7] : ""    // maritalStatus (not editable in this dialog)
            };
            
            int index = table.getItems().indexOf(employee);
            if (index >= 0) {
                table.getItems().remove(index);
                table.getItems().add(0, updatedEmployee);
            }
            
            // Update in allEmployees list (move to top)
            int allIndex = allEmployees.indexOf(employee);
            if (allIndex >= 0) {
                allEmployees.remove(allIndex);
                allEmployees.add(0, updatedEmployee);
            }
            
            // Save all changes to database via service layer
            try {
                Integer supervisorId = null;
                String supervisorValue = supervisorCombo.getValue();
                if (supervisorValue != null && !supervisorValue.isEmpty())
                    supervisorId = supervisorIdMap.get(supervisorValue);
                String birthdayStr = null;
                if (dobField.getText() != null && !dobField.getText().isEmpty()) {
                    try { birthdayStr = java.time.LocalDate.parse(dobField.getText(),
                        java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")).toString();
                    } catch (Exception ignored) { log.error("[BaseDashboard] " + ignored.getMessage()); }
                }
                java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
                data.put("firstName", firstName);   data.put("lastName", lastName);
                data.put("birthday", birthdayStr);  data.put("phone", phoneField.getText().trim());
                data.put("email", email);            data.put("gender", genderCombo.getValue());
                data.put("position", position);      data.put("department", department);
                data.put("status", statusCombo.getValue()); data.put("supervisorId", supervisorId);
                data.put("basicSalary",       basicSalary.isEmpty() ? 0.0 : Double.parseDouble(basicSalary));
                data.put("riceSubsidy",       riceSubsidy.isEmpty() ? 0.0 : Double.parseDouble(riceSubsidy));
                data.put("phoneAllowance",    phoneAllowance.isEmpty() ? 0.0 : Double.parseDouble(phoneAllowance));
                data.put("clothingAllowance", clothingAllowance.isEmpty() ? 0.0 : Double.parseDouble(clothingAllowance));
                data.put("streetNum", streetNumField.getText().trim());  data.put("streetName", streetNameField.getText().trim());
                data.put("roomNumber", roomNumberField.getText().trim()); data.put("floorNumber", floorNumberField.getText().trim());
                data.put("buildingName", buildingNameField.getText().trim()); data.put("barangay", barangayField.getText().trim());
                data.put("city", city); data.put("province", provinceField.getText().trim()); data.put("postalCode", postalCodeField.getText().trim());
                data.put("sss",        sssToFollow.isSelected()     ? null : sssField.getText().trim());
                data.put("philhealth", philToFollow.isSelected()    ? null : philhealthField.getText().trim());
                data.put("pagibig",    pagibigToFollow.isSelected() ? null : pagibigField.getText().trim());
                data.put("tin",        tinToFollow.isSelected()     ? null : tinField.getText().trim());
                com.motorph.payroll.service.DashboardDataService.updateEmployee(employeeId, data);
                if ("Regular".equalsIgnoreCase(statusCombo.getValue())) {
                    com.motorph.payroll.service.DashboardDataService.seedLeaveBalancesForEmployee(employeeId);
                }

            } catch (Exception ex) {
                d.showAlert("Database Error", "Could not update employee: " + ex.getMessage());
                log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                return;
            }
            
            d.showAlert("Success", "Employee " + employeeId + " has been updated successfully!");
            updateStage.close();
        });
        
        buttonBox.getChildren().addAll(cancelBtn, saveBtn);
        
        layout.getChildren().addAll(
            titleLabel,
            personalGrid,
            employmentInfoGrid,
            addressGrid,
            compGrid,
            govGrid,
            buttonBox
        );
        
        scrollPane.setContent(layout);
        
        Scene scene = new Scene(scrollPane);
        updateStage.setScene(scene);
        updateStage.show();
    }

    void openEmployeeProfileDialog(String employeeId) {
        d.openEmployeeProfileDialog(employeeId, true);
    }

    void openEmployeeProfileDialog(String employeeId, boolean showSalary) {
        Stage profileStage = new Stage();
        profileStage.initModality(Modality.APPLICATION_MODAL);
        profileStage.setTitle("Employee Profile - " + employeeId + " - MotorPH");
        profileStage.setWidth(900);
        profileStage.setHeight(830);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle("-fx-background-color: #f6f8fa;");

        VBox mainContainer = new VBox(16);
        mainContainer.setPadding(new Insets(24));
        mainContainer.setStyle("-fx-background-color: #f6f8fa;");

        // Header Section
        VBox headerBox = new VBox(12);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPrefWidth(815);
        headerBox.setMaxWidth(815);
        headerBox.setMinWidth(815);
        headerBox.setPadding(new Insets(20, 24, 20, 24));
        headerBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 6, 0, 0, 0); -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 8;");

        Text profileTitle = new Text("Employee Profile");
        profileTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 24));
        profileTitle.setStyle("-fx-fill: #1f2937;");

        Label nameLabel = new Label("Loading...");
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 18));
        nameLabel.setStyle("-fx-fill: #374151;");

        Label idLabel = new Label("ID: " + employeeId);
        idLabel.setFont(Font.font("Segoe UI", 13));
        idLabel.setStyle("-fx-fill: #6b7280;");

        headerBox.getChildren().addAll(profileTitle, nameLabel, idLabel);

        // Content Columns - Fixed width distribution
        HBox columnsContainer = new HBox(20);
        columnsContainer.setPrefWidth(852);
        columnsContainer.setMaxWidth(852);
        columnsContainer.setMinWidth(852);

        VBox leftColumn = new VBox(20);
        leftColumn.setPrefWidth(416);
        leftColumn.setMaxWidth(416);
        leftColumn.setMinWidth(416);

        VBox rightColumn = new VBox(20);
        rightColumn.setPrefWidth(416);
        rightColumn.setMaxWidth(416);
        rightColumn.setMinWidth(416);
        
        // Load employee data via service layer
        java.util.Map<String, String> pd =
            com.motorph.payroll.service.DashboardDataService.getEmployeeFormDetails(employeeId);
        if (pd.isEmpty()) {
            d.showAlert("Error", "Employee not found in database.");
        } else {
            java.util.function.Function<String, String> def =
                (v) -> { String x = pd.getOrDefault(v, null); return (x == null || x.isBlank()) ? "—" : x; };

            String firstName = pd.getOrDefault("firstName", "");
            String lastName  = pd.getOrDefault("lastName", "");
            nameLabel.setText(firstName + " " + lastName);

            // Email: fall back to generated if not stored
            String emailDisplay = pd.getOrDefault("email", "");
            if (emailDisplay == null || emailDisplay.isBlank()) emailDisplay = employeeId + "@motorph.com";

            // Address: build from parts
            java.util.StringJoiner addrJoiner = new java.util.StringJoiner(", ");
            for (String part : new String[]{
                    pd.get("streetNum"), pd.get("streetName"), pd.get("barangay"),
                    pd.get("city"), pd.get("province")}) {
                if (part != null && !part.isBlank()) addrJoiner.add(part);
            }
            String address = addrJoiner.length() > 0 ? addrJoiner.toString() : "—";

            // Currency formatter
            java.util.function.Function<String, String> fmtCur = (v) -> {
                try { return "₱" + String.format("%,.2f", Double.parseDouble(v)); }
                catch (Exception ignored) { return "—"; }
            };

            // Leave credits
            String[] lc = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(employeeId);

            // For gov IDs: null means "To Follow" (not yet acquired), matching itobasis behaviour
            java.util.function.Function<String, String> govDef =
                (v) -> { String x = pd.getOrDefault(v, null); return (x == null || x.isBlank()) ? "To Follow" : x; };

            // LEFT COLUMN
            leftColumn.getChildren().addAll(
                createProfileSection("Personal Information", new String[][]{
                    {"Employee ID:", employeeId},
                    {"Full Name:", firstName + " " + lastName},
                    {"Date of Birth:", def.apply("birthday")},
                    {"Gender:", def.apply("gender")},
                    {"Marital Status:", def.apply("maritalStatus")}
                }),
                createProfileSection("Contact Information", new String[][]{
                    {"Email Address:", emailDisplay},
                    {"Phone Number:", def.apply("phone")},
                    {"Address:", address}
                }),
                createProfileSection("Government Identifiers", new String[][]{
                    {"Tax ID (TIN):", govDef.apply("tin")},
                    {"SSS Number:", govDef.apply("sss")},
                    {"PhilHealth:", govDef.apply("philhealth")},
                    {"Pag-IBIG (HDMF):", govDef.apply("pagibig")}
                })
            );

            // RIGHT COLUMN
            String supName = pd.getOrDefault("supervisorName", null);
            String salary  = pd.getOrDefault("basicSalary", null);
            rightColumn.getChildren().addAll(
                createProfileSection("Employment Information", new String[][]{
                    {"Department:", def.apply("department")},
                    {"Position:", def.apply("position")},
                    {"Date Hired:", def.apply("hireDate")},
                    {"Employment Status:", def.apply("status")},
                    {"Supervisor:", (supName != null && !supName.isBlank()) ? supName : "—"}
                }),
                (showSalary ? createProfileSection("Salary Information", new String[][]{
                    {"Basic Salary:", fmtCur.apply(salary)},
                    {"Rice Subsidy:", fmtCur.apply(pd.getOrDefault("riceSubsidy",""))},
                    {"Phone Allowance:", fmtCur.apply(pd.getOrDefault("phoneAllowance",""))},
                    {"Clothing Allowance:", fmtCur.apply(pd.getOrDefault("clothingAllowance",""))}
                }) : new VBox()),
                createProfileSection("Leave Information", new String[][]{
                    {"Total Leave Credits:", lc[0]},
                    {"Sick Leave:", lc[1]},
                    {"Vacation Leave:", lc[2]}
                })
            );
        }
        
        columnsContainer.getChildren().addAll(leftColumn, rightColumn);
        
        // Close button
        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 10 25; -fx-background-radius: 5;");
        closeBtn.setOnAction(e -> profileStage.close());
        
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.CENTER);
        closeBox.setPadding(new Insets(10, 0, 0, 0));
        
        mainContainer.getChildren().addAll(headerBox, columnsContainer, closeBox);
        scrollPane.setContent(mainContainer);
        
        Scene scene = new Scene(scrollPane);
        profileStage.setScene(scene);
        profileStage.show();
    }

    VBox createProfileSection(String title, String[][] fields) {
        VBox sectionBox = new VBox(12);
        sectionBox.setPadding(new Insets(16));
        sectionBox.setPrefWidth(376);
        sectionBox.setMaxWidth(376);
        sectionBox.setMinWidth(376);
        sectionBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 4, 0, 0, 0); -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Label sectionTitle = new Label(title);
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        sectionTitle.setTextFill(Color.web("#1f2937"));
        
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPrefWidth(344);
        
        int row = 0;
        for (String[] field : fields) {
            Label fieldLabel = new Label(field[0]);
            fieldLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
            fieldLabel.setTextFill(Color.web("#374151"));
            fieldLabel.setPrefWidth(120);
            
            Label valueLabel = new Label(field[1]);
            valueLabel.setFont(Font.font("Segoe UI", 12));
            valueLabel.setTextFill(Color.web("#1f2937"));
            valueLabel.setStyle("-fx-background-color: #f9fafb; -fx-background-radius: 4; -fx-padding: 6 8; -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 4;");
            valueLabel.setPrefWidth(212);
            valueLabel.setWrapText(true);
            
            grid.add(fieldLabel, 0, row);
            grid.add(valueLabel, 1, row);
            row++;
        }
        
        sectionBox.getChildren().addAll(sectionTitle, grid);
        return sectionBox;
    }

    void openEmployeeManagement() {
        try {
            Stage empStage = new Stage();
            empStage.setTitle("Employee Management - MotorPH");
            empStage.setWidth(1000);
            empStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Employee Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox searchBox = new HBox(10);
            searchBox.setAlignment(Pos.CENTER_LEFT);
            TextField searchField = new TextField();
            searchField.setPromptText("Search by name, ID, or department...");
            searchField.setPrefWidth(400);
            Button searchBtn = new Button("Search");
            searchBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
            searchBox.getChildren().addAll(new Label("Search:"), searchField, searchBtn);

            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER_LEFT);
            Button addEmpBtn = new Button("+ Add Employee");
            addEmpBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            Button editBtn = new Button("Edit");
            Button deleteBtn = new Button("Delete");
            deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white;");
            Button exportBtn = new Button("Export to CSV");
            exportBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white;");
            actionBox.getChildren().addAll(addEmpBtn, editBtn, deleteBtn, exportBtn);

            TableView<String> empTable = new TableView<>();
            empTable.setPrefHeight(450);

            TableColumn<String, String> idCol = new TableColumn<>("Employee ID");
            TableColumn<String, String> nameCol = new TableColumn<>("Name");
            nameCol.setPrefWidth(200);
            TableColumn<String, String> deptCol = new TableColumn<>("Department");
            TableColumn<String, String> posCol = new TableColumn<>("Position");
            TableColumn<String, String> statusCol = new TableColumn<>("Status");
            empTable.getColumns().addAll(idCol, nameCol, deptCol, posCol, statusCol);

            empTable.getItems().addAll("10001 - Juan Dela Cruz - IT - Developer - Active",
                "10002 - Maria Santos - HR - Specialist - Active",
                "10003 - Pedro Reyes - Finance - Analyst - Active");

            addEmpBtn.setOnAction(e -> {
                d.showAlert("Add Employee", "Employee creation form would open here.\n\nFields:\n- Personal Information\n- Employment Details\n- Department Assignment\n- Salary Grade");
            });

            exportBtn.setOnAction(e -> {
                if (empTable.getItems().isEmpty()) {
                    d.showAlert("No Data", "No employee data to export.");
                    return;
                }
                java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                    empStage, "Save Employee List",
                    "employee_list_" + java.time.LocalDate.now().toString().replace("-", "") + ".csv");
                if (file == null) return;
                try {
                    StringBuilder csv = new StringBuilder();
                    csv.append("Employee ID,Name,Department,Position,Status\n");
                    for (String row : empTable.getItems()) {
                        csv.append(row.replace(" - ", ",")).append("\n");
                    }
                    com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                    d.showAlert("Export Successful", "Employee list saved to:\n" + file.getAbsolutePath());
                } catch (Exception ex) {
                    d.showAlert("Export Failed", "Could not save file: " + ex.getMessage());
                }
            });
            
            layout.getChildren().addAll(titleLabel, searchBox, actionBox, empTable);
            
            Scene scene = new Scene(layout);
            empStage.setScene(scene);
            empStage.show();
            
        } catch (Exception e) {
            d.showAlert("Error", "Could not open Employee Management: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    void addNumericInputFilter(TextField field) {
        field.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*(\\.\\d{0,2})?")) {
                field.setText(oldValue);
            }
        });
    }

    void addPhoneInputFilter(TextField field) {
        field.textProperty().addListener((observable, oldValue, newValue) -> {
            // Allow only digits, optional + at start, and max 15 characters
            if (!newValue.matches("\\+?\\d{0,15}")) {
                field.setText(oldValue);
            }
        });
    }

    void setupEmployeeFieldInputFilters(TextField phoneField, 
                                              TextField basicSalaryField, 
                                              TextField riceSubsidyField, 
                                              TextField phoneAllowanceField, 
                                              TextField clothingAllowanceField) {
        // Add input filters to all relevant fields
        addPhoneInputFilter(phoneField);
        addNumericInputFilter(basicSalaryField);
        addNumericInputFilter(riceSubsidyField);
        addNumericInputFilter(phoneAllowanceField);
        addNumericInputFilter(clothingAllowanceField);
    }

    StringBuilder validateEmployeeData(String firstName, String lastName, String email,
            String streetNumber, String streetName, String barangay, String city, String province, String postalCode,
            String phoneNumber, String position, String department, String status,
            String basicSalary, String riceSubsidy, String phoneAllowance, String clothingAllowance,
            boolean validateEmailFormat, boolean validateStatus) {
        
        StringBuilder errors = new StringBuilder();
        
        // Personal information validation
        if (firstName.isEmpty()) errors.append("- First name is required\n");
        if (lastName.isEmpty()) errors.append("- Last name is required\n");
        
        // Address fields validation
        if (streetNumber.isEmpty()) errors.append("- Street number is required\n");
        if (streetName.isEmpty()) errors.append("- Street name is required\n");
        if (barangay.isEmpty()) errors.append("- Barangay is required\n");
        if (city.isEmpty()) errors.append("- City is required\n");
        if (province.isEmpty()) errors.append("- Province is required\n");
        if (postalCode.isEmpty()) errors.append("- Postal code is required\n");
        
        // Contact information validation
        if (phoneNumber.isEmpty()) errors.append("- Phone number is required\n");
        
        // Employment validation
        if (position == null) errors.append("- Position is required\n");
        if (department == null) errors.append("- Department is required\n");
        if (validateStatus && status == null) errors.append("- Status is required\n");
        
        // Email validation (only if format validation is requested)
        if (validateEmailFormat && !email.isEmpty() && !com.motorph.payroll.util.ValidationUtil.isValidEmail(email)) {
            errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getEmailErrorMessage()).append("\n");
        }
        
        // Salary and allowances validation
        if (basicSalary.isEmpty()) errors.append("- Basic salary is required\n");
        if (riceSubsidy.isEmpty()) errors.append("- Rice subsidy is required\n");
        if (phoneAllowance.isEmpty()) errors.append("- Phone allowance is required\n");
        if (clothingAllowance.isEmpty()) errors.append("- Clothing allowance is required\n");
        
        // Numeric validation - no negative values allowed
        try {
            double basicSalaryValue = Double.parseDouble(basicSalary);
            if (basicSalaryValue <= 0) errors.append("- Basic salary must be greater than zero\n");
        } catch (NumberFormatException ex) {
            errors.append("- Basic salary must be a valid number\n");
        }
        
        try {
            double riceValue = Double.parseDouble(riceSubsidy);
            if (riceValue < 0) errors.append("- Rice subsidy cannot be negative\n");
        } catch (NumberFormatException ex) {
            errors.append("- Rice subsidy must be a valid number\n");
        }
        
        try {
            double phoneValue = Double.parseDouble(phoneAllowance);
            if (phoneValue < 0) errors.append("- Phone allowance cannot be negative\n");
        } catch (NumberFormatException ex) {
            errors.append("- Phone allowance must be a valid number\n");
        }
        
        try {
            double clothingValue = Double.parseDouble(clothingAllowance);
            if (clothingValue < 0) errors.append("- Clothing allowance cannot be negative\n");
        } catch (NumberFormatException ex) {
            errors.append("- Clothing allowance must be a valid number\n");
        }
        
        return errors;
    }

    public void addEmployeeAdd() {
        try {
            if (d.addEmployee_employeeID.getText().isEmpty()
                    || d.addEmployee_firstName.getText().isEmpty()
                    || d.addEmployee_lastName.getText().isEmpty()
                    || d.addEmployee_gender.getValue() == null
                    || d.addEmployee_phoneNum.getText().isEmpty()
                    || d.addEmployee_position.getText().isEmpty()
                    || d.addEmployee_salary.getText().isEmpty()) {
                new Alert(Alert.AlertType.ERROR,  "Please fill in all required fields.").showAndWait();
            } else {
                new Alert(Alert.AlertType.INFORMATION, "Employee record saved successfully.").showAndWait();
                addEmployeeClear();
            }
        } catch (Exception e) { log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());; }
    }

    public void addEmployeeClear() {
        d.addEmployee_employeeID.setText("");
        d.addEmployee_firstName.setText("");
        d.addEmployee_lastName.setText("");
        d.addEmployee_gender.setValue(null);
        if (d.addEmployee_civilStatus != null) d.addEmployee_civilStatus.setValue(null);
        d.addEmployee_phoneNum.setText("");
        d.addEmployee_position.setText("");
        d.addEmployee_salary.setText("");
        if (d.addEmployee_taxStatus != null) d.addEmployee_taxStatus.setValue(null);
    }

    void initializeEmployeeForm() {
        d.addEmployee_gender.getItems().addAll("Male", "Female");
        if (d.addEmployee_civilStatus != null) {
            d.addEmployee_civilStatus.getItems().addAll("Single", "Married", "Widowed", "Separated");
        }
        if (d.addEmployee_taxStatus != null) {
            d.addEmployee_taxStatus.getItems().addAll("Zero", "Minimal", "Regular");
        }
    }

    String getValueOrDefault(String value) {
        return (value != null && !value.isEmpty()) ? value : "To Follow";
    }

    String formatDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "Not specified";
        try {
            java.time.LocalDate date = java.time.LocalDate.parse(dateStr);
            return date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        } catch (Exception e) {
            return dateStr;
        }
    }

    VBox createSectionBox(String title) {
        VBox section = new VBox(10);
        section.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLabel.setTextFill(Color.web("#1f2937"));
        
        section.getChildren().add(titleLabel);
        return section;
    }

    boolean isTopLevelPosition(String position) {
        return position != null && (
            position.equals("Chief Executive Officer") ||
            position.equals("Chief Operating Officer") ||
            position.equals("Chief Finance Officer") ||
            position.equals("Chief Marketing Officer") ||
            position.equals("Accounting Head")
        );
    }

    void addFormField(GridPane grid, int row, String labelText, Region field) {
        Label label = new Label(labelText);
        label.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        label.setTextFill(Color.web("#374151"));
        
        field.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        if (field instanceof TextField) {
            ((TextField) field).setPrefWidth(250);
        } else if (field instanceof ComboBox) {
            ((ComboBox<?>) field).setPrefWidth(250);
        } else if (field instanceof DatePicker) {
            ((DatePicker) field).setPrefWidth(250);
        } else if (field instanceof HBox) {
            field.setStyle("-fx-background-color: transparent;");
        }
        
        grid.add(label, 0, row);
        grid.add(field, 1, row);
    }

    LocalDate parseDateField(javafx.scene.control.TextField tf) {
        String text = tf.getText() == null ? "" : tf.getText().trim();
        if (text.isEmpty()) return null;
        try { return LocalDate.parse(text, java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")); }
        catch (Exception e) { return null; }
    }

    void showCustomDatePicker(javafx.scene.control.TextField targetField, javafx.stage.Window owner) {
        Stage pickerStage = new Stage();
        pickerStage.initOwner(owner);
        pickerStage.initModality(Modality.APPLICATION_MODAL);
        pickerStage.setTitle("Select Date");
        pickerStage.setWidth(320);
        pickerStage.setResizable(true);
        
        VBox layout = new VBox(10);
        layout.setPadding(new Insets(15));
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setStyle("-fx-background-color: white;");
        
        Label titleLabel = new Label("Select Year Range");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        HBox navBox = new HBox(10);
        navBox.setAlignment(Pos.CENTER);
        
        Button prevBtn = new Button("◀");
        prevBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10;");
        
        Label rangeLabel = new Label("");
        rangeLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        
        Button nextBtn = new Button("▶");
        nextBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10;");
        
        navBox.getChildren().addAll(prevBtn, rangeLabel, nextBtn);
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setAlignment(Pos.CENTER);
        
        layout.getChildren().addAll(titleLabel, navBox, grid);
        
        // State variables stored in arrays for mutability in lambdas
        final int[] currentRangeStart = {2000};
        final int[] selectedYear = {0};
        final int[] selectedMonth = {0};
        final String[] viewMode = {"RANGE"}; // RANGE, YEARS, MONTHS, DAYS
        
        // Use array to hold the Consumer reference for recursive lambda
        @SuppressWarnings("unchecked")
        final java.util.function.Consumer<String>[] updateGrid = new java.util.function.Consumer[1];
        
        updateGrid[0] = (mode) -> {
            grid.getChildren().clear();
            viewMode[0] = mode;
            
            if ("RANGE".equals(mode)) {
                pickerStage.setHeight(280);
                titleLabel.setText("Select Year Range");
                rangeLabel.setText(currentRangeStart[0] + " - " + (currentRangeStart[0] + 9));
                
                // Show 6 year ranges (each 10 years)
                for (int i = 0; i < 6; i++) {
                    int start = currentRangeStart[0] + (i * 10);
                    int end = start + 9;
                    Button rangeBtn = new Button(start + " - " + end);
                    rangeBtn.setPrefWidth(140);
                    rangeBtn.setPrefHeight(40);
                    rangeBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-background-radius: 5;");
                    rangeBtn.setOnAction(e -> {
                        currentRangeStart[0] = start;
                        updateGrid[0].accept("YEARS");
                    });
                    grid.add(rangeBtn, i % 2, i / 2);
                }
            } else if ("YEARS".equals(mode)) {
                pickerStage.setHeight(320);
                titleLabel.setText("Select Year");
                rangeLabel.setText(currentRangeStart[0] + " - " + (currentRangeStart[0] + 9));
                
                for (int i = 0; i < 10; i++) {
                    int year = currentRangeStart[0] + i;
                    Button yearBtn = new Button(String.valueOf(year));
                    yearBtn.setPrefWidth(80);
                    yearBtn.setPrefHeight(40);
                    yearBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-background-radius: 5;");
                    yearBtn.setOnAction(e -> {
                        selectedYear[0] = year;
                        updateGrid[0].accept("MONTHS");
                    });
                    grid.add(yearBtn, i % 3, i / 3);
                }
                
                Button backBtn = new Button("← Back");
                backBtn.setPrefWidth(80);
                backBtn.setPrefHeight(40);
                backBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
                backBtn.setOnAction(e -> updateGrid[0].accept("RANGE"));
                grid.add(backBtn, 1, 4);
            } else if ("MONTHS".equals(mode)) {
                titleLabel.setText("Select Month (" + selectedYear[0] + ")");
                rangeLabel.setText("");
                
                String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
                for (int i = 0; i < 12; i++) {
                    final int month = i + 1;
                    Button monthBtn = new Button(months[i]);
                    monthBtn.setPrefWidth(80);
                    monthBtn.setPrefHeight(40);
                    monthBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-background-radius: 5;");
                    monthBtn.setOnAction(e -> {
                        selectedMonth[0] = month;
                        updateGrid[0].accept("DAYS");
                    });
                    grid.add(monthBtn, i % 3, i / 3);
                }
                
                Button backBtn = new Button("← Back");
                backBtn.setPrefWidth(80);
                backBtn.setPrefHeight(40);
                backBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
                backBtn.setOnAction(e -> updateGrid[0].accept("YEARS"));
                grid.add(backBtn, 1, 4);
            } else if ("DAYS".equals(mode)) {
                titleLabel.setText("Select Day (" + selectedYear[0] + "-" + String.format("%02d", selectedMonth[0]) + ")");
                rangeLabel.setText("");

                java.time.YearMonth yearMonth = java.time.YearMonth.of(selectedYear[0], selectedMonth[0]);
                int daysInMonth = yearMonth.lengthOfMonth();
                // Compute rows needed and resize window so no dates are clipped
                java.time.LocalDate firstDayTmp = java.time.LocalDate.of(selectedYear[0], selectedMonth[0], 1);
                int startColTmp = firstDayTmp.getDayOfWeek().getValue() % 7;
                int calRows = (int) Math.ceil((startColTmp + daysInMonth) / 7.0);
                // header(row 0) + calRows of day-btns + back-btn row
                // each btn row ≈ 35px, vgap=10, plus title/nav/padding ≈ 130px
                pickerStage.setHeight(130 + (calRows + 2) * 45 + 20);
                
                String[] dayHeaders = {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
                for (int i = 0; i < 7; i++) {
                    Label dayLabel = new Label(dayHeaders[i]);
                    dayLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
                    dayLabel.setTextFill(Color.web("#6c757d"));
                    dayLabel.setPrefWidth(35);
                    dayLabel.setAlignment(Pos.CENTER);
                    grid.add(dayLabel, i, 0);
                }
                
                java.time.LocalDate firstDay = java.time.LocalDate.of(selectedYear[0], selectedMonth[0], 1);
                int startDayOfWeek = firstDay.getDayOfWeek().getValue() % 7;
                
                int row = 1;
                int col = startDayOfWeek;
                for (int day = 1; day <= daysInMonth; day++) {
                    final int selectedDay = day;
                    Button dayBtn = new Button(String.valueOf(day));
                    dayBtn.setPrefWidth(35);
                    dayBtn.setPrefHeight(35);
                    dayBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 3; -fx-background-radius: 3; -fx-padding: 5;");
                    dayBtn.setOnAction(e -> {
                        java.time.LocalDate selectedDate = java.time.LocalDate.of(selectedYear[0], selectedMonth[0], selectedDay);
                        targetField.setText(selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
                        pickerStage.close();
                    });
                    grid.add(dayBtn, col, row);
                    col++;
                    if (col > 6) {
                        col = 0;
                        row++;
                    }
                }
                
                Button backBtn = new Button("← Back");
                backBtn.setPrefWidth(100);
                backBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
                backBtn.setOnAction(e -> updateGrid[0].accept("MONTHS"));
                grid.add(backBtn, 0, row + 1, 7, 1);
            }
        };
        
        // Navigation button handlers
        prevBtn.setOnAction(e -> {
            if ("RANGE".equals(viewMode[0])) {
                currentRangeStart[0] -= 60;
                updateGrid[0].accept("RANGE");
            } else if ("YEARS".equals(viewMode[0])) {
                currentRangeStart[0] -= 10;
                updateGrid[0].accept("YEARS");
            }
        });
        
        nextBtn.setOnAction(e -> {
            if ("RANGE".equals(viewMode[0])) {
                currentRangeStart[0] += 60;
                updateGrid[0].accept("RANGE");
            } else if ("YEARS".equals(viewMode[0])) {
                currentRangeStart[0] += 10;
                updateGrid[0].accept("YEARS");
            }
        });
        
        updateGrid[0].accept("RANGE");
        
        Scene scene = new Scene(layout);
        pickerStage.setScene(scene);
        pickerStage.show();
    }
}
