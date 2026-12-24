# MotorPH Payroll System

Finalized MotorPH Payroll Management System: Built with JavaFX, Maven and MySQL.

## Features

- **Role-Based Dashboards**: Specialized interfaces for each department
- **Employee Management**: Complete employee profile management
- **Payroll Processing**: Automated payroll calculation and generation
- **Payslip Management**: Individual and bulk payslip generation with professional PDF export
- **PDF Report Generation**: JasperReports integration for payslips, attendance, and payroll reports
- **Authentication**: Role-based user authentication system
- **Database Integration**: MySQL database with comprehensive data management

## Application Walkthrough

The following screenshots illustrate the typical flow of the application from login through each role-based dashboard.

### 1. Login
Users authenticate using their Employee ID and password. Access is granted based on the employee's assigned role in the system.

<img src="src/main/resources/images/login.png" width="600"/>

### 2. Welcome Screen
After a successful login, the user is greeted with a welcome screen before being redirected to their role-specific dashboard.

<img src="src/main/resources/images/welcome.png" width="600"/>

### 3. Employee Dashboard
All users have access to the Employee self-service dashboard where they can view their profile, payslips, attendance records, and submit leave requests.

<img src="src/main/resources/images/employee.png" width="600"/>

### 4. Finance & Payroll Dashboard
Finance and Payroll staff can process payroll, generate payslips, view financial reports, and manage payroll records for all employees.

<img src="src/main/resources/images/financeandpayroll.png" width="600"/>

### 5. HR Dashboard
HR personnel can manage employee records, handle leave approvals, monitor attendance, and oversee employment status changes.

<img src="src/main/resources/images/HR.png" width="600"/>

### 6. Management Dashboard
Cross-department managers (Operations, Sales, Marketing) and executive-level managers (Directors, VPs) have oversight of team attendance, leave approvals, and strategic planning.

<img src="src/main/resources/images/admin1.png" width="600"/>

### 7. IT Dashboard
IT staff can manage system access, monitor user accounts, and handle technical configurations within the system.

<img src="src/main/resources/images/IT.png" width="600"/>

### 8. Admin Dashboard
Executive-level users (CEO, COO, CFO, CMO) have full system access including all dashboards, reports, and administrative controls.

<img src="src/main/resources/images/admin1.png" width="600"/>
<img src="src/main/resources/images/admin2.png" width="600"/>

## Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **MySQL 8.0+**
- **JavaFX 17**
- **JasperReports 6.20.6** (included in Maven dependencies)

## Installation and Setup

### 1. Clone the Repository
```bash
git clone https://github.com/MGALARIO/MotorPH_AOOP_Codes.git
cd MotorPH_AOOP_Codes
```

### 2. Database Setup

**Important**: The database file `payrollsystem_db_aoop.sql` is included in the project root. You must recreate this database in MySQL before running the application.

```sql
-- Create database
CREATE DATABASE payrollsystem_db_aoop;

-- Import the provided database file
-- Method 1: Using MySQL command line
mysql -u root -p payrollsystem_db_aoop < payrollsystem_db_aoop.sql

-- Method 2: Using MySQL Workbench
-- 1. Open MySQL Workbench
-- 2. Connect to your MySQL server
-- 3. Select the payrollsystem_db_aoop database
-- 4. File > Run SQL Script > select payrollsystem_db_aoop.sql

-- Create user (optional)
CREATE USER 'motorph'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON payrollsystem_db_aoop.* TO 'motorph'@'localhost';
FLUSH PRIVILEGES;
```

**Data Note**: Clean dummy attendance data was created for the year 2025 for demonstration purposes. The actual MotorPH attendance data provided by MMDC had structural issues, formatting problems, and missing relevant fields (incomplete attendance, differing time in/clock out records, etc.). Therefore, dummy 2025 data was created to ensure proper functionality for this demo.

### 3. Configure Database Connection
Update the database credentials in:
`src/main/resources/db.properties`

```properties
db.url=jdbc:mysql://localhost:3306/payrollsystem_db_aoop
db.user=root
db.password=password123
```

> **Note**: The application loads database configuration from `db.properties` file, not from hardcoded values in Java files.

### 4. Run the Application
```bash
mvn javafx:run
```

## Default Users

| Employee ID | Name | Position | Dashboard Access | Password |
|-------------|------|----------|------------------|----------|
| 10008 | Alice Romualdez | HR Rank and File | HR Dashboard + Employee Dashboard | password123 |
| 10006 | Andrea Mae Villanueva | HR Manager | HR Management Dashboard + Employee Dashboard | password123 |
| 10013 | Martha Farala | Payroll Rank and File | Financial Management & Payroll Processing + Employee Dashboard | password123 |
| 10011 | Anthony Salcedo | Payroll Manager | Financial Management & Payroll Oversight + Employee Dashboard | password123 |
| 10010 | Roderick Alvaro | Accounting Head | Financial Management & Payroll Oversight + Employee Dashboard | password123 |
| 10005 | Eduard Hernandez | IT Operations and Systems | System Administration & IT Support + Employee Dashboard | password123 |
| 10041 | Michael Galario | IT Manager | IT Management & System Administration + Access Request Review + Employee Dashboard | password123 |
| 10001 | Manuel III Garcia | Chief Executive Officer | Admin Dashboard + Employee Dashboard | password123 |

### Dashboard Access Summary:
- **Admin Dashboard**: Executive leadership (CEO, COO, CFO, CMO)
- **Management Dashboard**: Cross-department managers (Operations, Sales, Marketing) and executive-level managers (Directors, VPs)
- **Finance Dashboard**: Payroll processing, financial reporting, accounting (Finance & Payroll roles)
- **HR Dashboard**: Human Resources specialists and staff
- **IT Dashboard**: Information Technology staff and support
- **Employee Dashboard**: All users have access to self-service features

> **Note**: Since the original database did not include an IT department head/manager position, Michael Galario (emp_id 10041) has been added as IT Manager to enable testing of the IT supervisor "Access Request Review" functionality. Eduard Hernandez (10005) now reports to Michael Galario.
>
> **IT Department Structure**: Eduard Hernandez (10005) - "IT Operations and Systems" is a rank-and-file IT staff member who now reports to Michael Galario (10041) - "IT Manager". This establishes a proper supervisor-subordinate relationship for testing the IT Access Request Approval workflow.

### Role-Specific Dashboard Access and Capabilities

The system differentiates dashboard access based on role level (rank-and-file vs supervisor) to align with Philippine industry standards. You will see different dashboards for different roles in the same department. Supervisors receive additional approval and oversight features while maintaining their department-specific capabilities.

| Dashboard | Rank and File | Supervisor (Manager/Head) |
|---|---|---|
| **HRDashboard** | HR Department Dashboard | HR Management Dashboard + Pending Approvals stat card |
| **FinanceDashboard** | Financial Management & Payroll Processing | Financial Management & Payroll Oversight + Payroll Approval module |
| **ITDashboard** | System Administration & IT Support | IT Management & System Administration + Access Request Review module |
| **ManagementDashboard** | N/A - all MANAGEMENT users are supervisors by definition | Team & Department Oversight (regular: Manager, Team Lead) -> Executive Management Dashboard + Strategic Planning + Executive Reports modules (senior: Director, VP, General Manager) |
| **AdminDashboard** | N/A - all ADMIN users are executive leadership | N/A - all have identical full system access (CEO, COO, CFO, CMO) |
| **EmployeeDashboard** | Personal data only - payslip, attendance, leave (no distinction needed) | N/A - no supervisors are routed to EmployeeDashboard |

## Reports & PDF Generation

The system includes JasperReports integration for generating professional PDF reports with consistent formatting across all output formats.

### Available Reports:
- **Payslip Reports**: Individual employee payslips with detailed earnings, deductions, and benefits
- **Attendance Reports**: Comprehensive attendance summaries by department and date range  
- **Payroll Summary Reports**: Consolidated payroll data for financial reporting with department filtering

### Payslip Report

<img src="src/main/resources/images/payslipsample.png" width="800"/>

The Payslip Report provides a detailed breakdown of an individual employee's compensation for a specific pay period:
- **Employee Information**: Employee ID, name, position, department, and employment period
- **Earnings**: Basic salary, allowances (rice, phone, clothing), overtime, and other adjustments
- **Deductions**: Government contributions (SSS, PhilHealth, Pag-IBIG) and withholding tax
- **Net Pay**: Final take-home amount after all deductions
- **Payment Details**: Pay period dates, payslip number, and generation information
- **Professional Formatting**: MotorPH branding with company logo and standardized layout

### Monthly Payroll Summary Report

**All Departments - Page 1:**
<img src="src/main/resources/images/all department summary report page 1.png" width="800"/>

**All Departments - Page 2:**
<img src="src/main/resources/images/all department summary report page 2.png" width="800"/>

**HR Department Report:**
<img src="src/main/resources/images/HR Payroll MONTHLY PAYROLL SUMMARY REPORT.png" width="800"/>

The Monthly Payroll Summary Report provides a comprehensive view of payroll data with the following features:
- **Department Filtering**: HR and Finance users can filter by specific department or view all departments
- **Context-Based Reporting**: Regular employees see only their personal payroll data; HR/Finance see aggregated reports
- **PDF Header Context**: The exported PDF displays the report period and selected department (e.g., "Period: January 2025 | Department: IT") for clear identification
- **Government ID Information**: Displays SSS, PhilHealth, Pag-IBIG, and TIN numbers
- **Financial Breakdown**: Shows gross income, all deductions (SSS, PhilHealth, Pag-IBIG, withholding tax), and net pay
- **Summary Totals**: Includes total gross income, total deductions, and total net pay at the bottom

### Attendance Report

<img src="src/main/resources/images/attendanceasgeneratedbysupervisor.png" width="800"/>

The Attendance Report provides a comprehensive view of employee attendance records with the following features:
- **Sample Data**: The system includes sample attendance records for employee 10002 (Antonio Lim) demonstrating the attendance tracking functionality
- **Date Range Coverage**: 22 attendance records for March 2025 (03/01/2025 - 03/31/2025)
- **Time Tracking**: Various time-in records between 08:00 and 08:28 with calculated net hours ranging from 6.53 to 7.0 hours
- **Status Monitoring**: Tracks attendance status (Present/Late) based on clock-in times
- **Department Filtering**: HR users can filter by specific department or view all departments
- **PDF Export**: Professional PDF generation with MotorPH branding and standardized layout

### Generating Reports:
Reports can be generated from dashboards with appropriate access:
1. Navigate to desired report section (Finance, HR, or Management dashboards)
2. Select date range and filters
3. Click "Generate Report" to preview data
4. Click "Export CSV" or "Export PDF" to download the report

### Report Templates:
All reports use JasperReports templates located in `src/main/resources/reports/`:
- `payslip_report.jrxml` - Individual payslip template
- `attendance_report.jrxml` - Attendance timecard template  
- `payroll_summary_report.jrxml` - Payroll consolidation template

## Software Architecture

The system is a **layered (n-tier) monolith**: a JavaFX desktop application where
dependencies flow strictly top-down, from the presentation layer to the database.

```
ui  ->  service  ->  dao  ->  database  ->  MySQL
           |
         model (shared domain types)
```

![MotorPH architecture: UI to MySQL in four tiers](docs/diagrams/motorph-architecture.png)

| Layer | Package | Responsibility |
|-------|---------|----------------|
| Presentation | `ui` | JavaFX views and controllers. `BaseDashboard` is the shared shell (navigation, helpers, delegates); 13 package-private `*Views` classes build per-feature screens; `ui.dashboard` holds the role-specific dashboards (`EmployeeDashboard`, `AdminDashboard`, ...) |
| Business logic | `service` + `service.impl` | Interfaces (`AuthenticationService`, `PayrollService`, ...) with implementations. `DashboardDataService` is the facade through which the UI reaches `DashboardDAO` |
| Data access | `dao` + `dao.impl` | One DAO interface per entity with JDBC implementations. Row maps expose `java.time` types only, never `java.sql` types |
| Persistence | `database` | `IDatabaseConnection` abstraction, `MySQLDatabaseConnection` (DBCP2 pooled singleton), `SchemaMigrator` for DDL |
| Domain model | `model.{auth,employee,leave,payroll}` | `Employee` abstract hierarchy (`RankAndFile`, `Manager`, `HREmployee`, ...), enums, and result objects |

**Patterns used**: DAO (interface per entity), facade (`DashboardDataService`), singleton (`MySQLDatabaseConnection`, `AuthenticationServiceImpl`), factory + strategy for payroll calculation (`PayrollCalculatorFactory` -> `StandardPayrollCalculator` / `EnhancedPayrollCalculator` / `PhilippineDeductionCalculator`).

**Layering is machine-enforced**: `ArchitectureTest` (ArchUnit) fails the build if any `ui` class touches `java.sql` (`uiLayerDoesNotUseJdbc`) or if the DAO layer depends on the UI (`daoLayerDoesNotDependOnUi`).

## Project Structure

```
MotorPH_AOOP_Codes/
├── src/main/java/com/motorph/payroll/
│   ├── dao/                     # data access interfaces
│   ├── dao/impl/                # JDBC DAO implementations
│   ├── service/                 # business logic interfaces
│   ├── service/impl/            # service implementations
│   ├── model/                   # domain entities (auth, employee, leave, payroll)
│   ├── ui/                      # JavaFX presentation layer
│   ├── database/                # connection management + schema migration
│   ├── util/                    # reusable helpers
│   └── validation/              # input validation logic
├── src/main/resources/
│   ├── css/                     # Stylesheets
│   ├── icons/                   # Icon files
│   ├── images/                  # Image assets
│   ├── reports/                 # JasperReports templates
│   └── com/                     # Additional resources
├── pom.xml                      # Maven configuration
├── nbactions.xml                # NetBeans actions configuration
└── README.md                    # This file
```

## Key Dependencies

- **JasperReports 6.21.5**: Professional PDF report generation engine
- **JavaFX 21**: Modern UI framework for desktop applications
- **MySQL 8.0+** (Connector/J 26.10.0): Robust relational database backend
- **Maven 3.6+**: Build automation and dependency management
- **BCrypt**: Secure password hashing for authentication

## Development

### Build Project
```bash
mvn clean compile
```

### Package Application
```bash
mvn clean package
```

## Employee Role Workflows

### Employee Dashboard (All Users)
Every employee has access to self-service features:

**Common Workflow for All Employees:**
1. **Login** with Employee ID and password
2. **View Profile** - personal information, employment details
3. **View Payslips** - download monthly payslips and salary details
4. **View Attendance** - check clock-in/out records and attendance summary
5. **Submit Leave Request** - file leave applications and check status
6. **Logout** - secure session termination


### HR Department Workflows

#### HR Rank and File (Alice Romualdez - 10008)
**Employee Dashboard (Self-Service):**
- View personal payslip, attendance records, and leave history
- Submit own leave requests (Vacation, Sick, Emergency, Maternity, Paternity)
- Attach supporting documents to leave requests (PDF or image)
- Track own leave balance and request status

**HR Department Dashboard:**
- **Employee Records Management:**
  - Add new employee profiles
  - Update employee information
  - View employee directory
- **Attendance Tracking:**
  - Monitor employee attendance records
  - Generate attendance reports by date range and department
- **Leave Management:**
  - View and process all employee leave applications
  - Update leave records
  - Generate leave summary reports

#### HR Manager (Andrea Mae Villanueva - 10006) - Supervisor
**Employee Dashboard:** Same as above

**HR Management Dashboard:**
- All HR Rank and File capabilities PLUS:
- **Pending Approvals Module:**
  - Review leave requests from all employees
  - Approve/reject with comments
  - Track approval history
- **Team Oversight:**
  - Monitor HR team performance
  - Review attendance patterns
  - Strategic HR planning


### Finance Department Workflows

#### Payroll Rank and File (Martha Farala - 10013)
**Employee Dashboard:**
- View personal payslip, attendance, leave status
- Submit own leave requests

**Finance Dashboard:**
- **Payroll Processing:**
  - Calculate monthly payroll
  - Process employee deductions (SSS, PhilHealth, Pag-IBIG, tax)
  - Generate payslips with pending approval status
  - Export payroll reports
- **Payroll Adjustments:**
  - Correct and adjust existing payroll records
  - Delete or update processed payslips
- **Budget Planning:**
  - View department budget allocation
  - Review payroll cost breakdown
- **Financial Reports:**
  - Generate P&L, balance sheets, and financial summaries

#### Payroll Manager (Anthony Salcedo - 10011) - Supervisor
**Employee Dashboard:** Same as above

**Finance Dashboard (Supervisor View):**
- All Payroll Rank and File capabilities PLUS:
- **Payroll Approval Module:**
  - Review pending payslips
  - Approve/reject payroll calculations
  - Add approval comments
  - Track approval status
- **Financial Oversight:**
  - Review department budgets
  - Monitor payroll compliance
  - Generate financial summaries

#### Accounting Head (Roderick Alvaro - 10010) - Supervisor
**Employee Dashboard:** Same as above

**Finance Dashboard (Supervisor View):**
- Same as Payroll Manager capabilities
- **Accounting Focus:**
  - Review financial statements
  - Manage tax compliance
  - Audit payroll accuracy


### IT Department Workflows

#### IT Operations and Systems (Eduard Hernandez - 10005) - Rank and File
**Employee Dashboard:**
- View personal payslip, attendance, leave status
- Submit own leave requests

**IT Dashboard:**
- **Help Desk:**
  - Submit and track IT support tickets
  - Monitor ticket status (Open, In Progress, Resolved)
- **Security:**
  - New hire account setup and credential creation
  - Reset passwords and enable/disable accounts
  - **Request Elevated Access** - submit access requests for IT supervisor approval
- **System Monitor:**
  - View real-time system health and active sessions
- **Database Admin:**
  - View database backup and optimization status
- **Maintenance:**
  - Monitor system updates and patch status

#### IT Manager (Michael Galario - 10041) - Supervisor
**Employee Dashboard:** Same as above

**IT Dashboard (Supervisor View):**
- All IT Rank and File capabilities PLUS:
- **Access Request Review Module:**
  - Review elevated access requests from IT staff
  - Approve or reject with written justification
  - Track full request history per employee


### Executive Management Workflows

#### Chief Executive Officer (Manuel III Garcia - 10001)
**Employee Dashboard:** Same as above

**Admin Dashboard:**
- **HR and People:**
  - Employee Management: add, update, and manage all employee records
  - Attendance Tracking: view and manage all attendance records
  - Leave Management: review and approve or reject any employee leave request directly
- **Finance and Payroll:**
  - Payroll Processing: run and disburse employee payroll directly
  - Payroll Adjustments: correct and modify payroll records
  - Financial Reports: view P&L, balance sheets, and financial summaries
- **IT and System:**
  - IT Help Desk: manage and resolve all support tickets
  - Security and Accounts: manage user credentials and access control
  - System Maintenance: monitor system updates and health checks
- **Reports and Analytics:**
  - Department Reports: headcount, attendance, leave, and productivity summaries
  - Employee Directory: full company directory with role and salary information
  - Audit Trail: system-wide activity and change log


## Testing Supervisor Workflows

### IT Access Request Approval Flow

**Step 1: Submit Access Request (Rank-and-File)**
- Login as Eduard (10005) - IT Operations and Systems
- Navigate to IT Dashboard
- Click the Security module card
- Click the Account Management tab
- Click "Request Elevated Access" button
- Fill request form:
  - Select access type (Admin Access, System Configuration, Database Access)
  - Provide business justification
  - Set priority level (Low, Medium, High)
  - Submit request

**Step 2: Review and Approve (Supervisor)**
- Login as Michael (10041) - IT Manager
- Navigate to IT Dashboard
- Locate "Access Request Review" module card
- Click to open approval interface
- Review pending requests:
  - View request details (type, justification, priority)
  - Check employee history and compliance
  - Evaluate business need
- Take action:
  - Approve request with comments
  - Reject request with reason

**Step 3: Workflow Verification**
- Eduard can submit access requests through the Security module
- Michael can see all pending requests in the Access Request Review module
- Michael can view complete request details including type, justification, and priority
- Approval/rejection updates the request status in the database
- Both parties can track request status through their respective dashboards

**Step 4: Post-Approval Actions**
- Request status updated to approved/rejected in the database
- Eduard can check updated request status in the IT Dashboard
- Access request history retained for audit purposes

### Finance Payroll Approval Flow

**Step 1: Process Payroll (Rank-and-File)**
- Login as Martha (10013) - Payroll Rank and File
- Navigate to Finance Dashboard
- Select Payroll Processing module
- Choose payroll period (monthly cutoff)
- Process employee payroll:
  - Calculate basic salary
  - Add allowances (rice, phone, clothing)
  - Deduct contributions (SSS, PhilHealth, Pag-IBIG, tax)
  - Generate payslip with "Pending" status
- Save payroll for supervisor review

**Step 2: Review and Approve (Supervisor)**
- Login as Anthony (10011) - Payroll Manager
- Navigate to Finance Dashboard
- Click "Payroll Approval" module card
- Review pending payslips:
  - Verify payroll calculations
  - Check deduction accuracy
  - Validate overtime and adjustments
  - Review compliance with company policies
- Take action:
  - Approve individual payslips
  - Reject with correction requirements and notes

**Step 3: Workflow Verification**
- Martha can process payroll with proper calculations
- Anthony receives all pending payslips for review
- Anthony can view detailed breakdown of each payslip
- Approval system prevents duplicate processing
- Status updates from pending to approved/rejected
- Payslip approval status updated in the database upon action

**Step 4: Post-Approval Actions**
- Approved payslips status updated in the database
- Employees can view approved payslips from their Employee Dashboard
- Payroll records retain the approver name and timestamp for audit

### HR Leave Approval Flow

**Step 1: Submit Leave Request (Employee Self-Service)**
- Login as Alice (10008) - HR Rank and File
- Navigate to Employee Dashboard (the Employee tab, not HR Dashboard)
- Click "Leave" in the sidebar
- Click "Apply for Leave" button
- Fill leave details:
  - Select leave type (Vacation, Sick, Emergency, Maternity, Paternity)
  - Choose start and end dates
  - Provide reason/justification
  - Attach supporting documents if required (PDF or image files supported)
- Confirm and submit request

**Step 2: Review and Approve (Supervisor)**
- Login as Andrea (10006) - HR Manager
- Navigate to HR Dashboard
- Click "Pending Approvals" stat card
- Review leave requests:
  - Check employee leave balance and history
  - Verify dates and duration
  - Review reason and attached documentation
  - Check for department schedule conflicts
- Take action:
  - Approve leave request
  - Reject with specific reason

**Step 3: Workflow Verification**
- Alice submits leave through the Employee Dashboard self-service portal
- Andrea sees pending leave count on the Pending Approvals stat card
- Andrea can view all employee leave history and remaining balances
- System tracks all leave requests with timestamps and status
- Status updates from pending to approved/rejected upon supervisor action
- Leave balance is updated upon approval

**Step 4: Post-Approval Actions**
- Leave record status updated in the database
- Leave balance adjusted based on approved days
- Attendance records reflect the approved leave period
- Leave history is visible to both employee and HR upon next login

### Cross-Department Workflow Integration

**Manager Dashboard Oversight**
- Login as any cross-department manager
- View team attendance summaries
- Review and approve leave requests
- Monitor department performance metrics
- Senior managers (Directors, VPs) have access to Strategic Planning and Executive Reports modules

**Executive Dashboard Control**
- Login as CEO (10001)
- Access all department dashboards from one interface
- Navigate directly to any HR, Finance, IT, or Management module
- Generate company-wide reports
- Monitor organizational compliance via the Audit Trail module

**System Audit Trail**
- All approval actions are logged with timestamps
- Decision reasons are documented per entry
- Full activity log accessible from Admin Dashboard > Audit Trail module

## Unit Testing Summary

**Number of unit tests written:**
211 distinct automated test cases across 9 test classes.

**Classes covered by unit tests:**
AuthenticationServiceImpl, DashboardDataService, EmployeeServiceImpl, LeaveManagementService, PayrollServiceImpl, PayslipServiceImpl, ReportService, PhilippineDeductionCalculator, and ValidationUtil.

**Key business rules verified:**

- Password complexity enforcement, including uppercase and lowercase letters, digits, special characters, minimum length, and null-input handling.
- Username and system-role validation for Administrator, Human Resources, Payroll, IT, Finance, Employee, and Management-related position mappings.
- Authentication behavior for valid credentials, invalid passwords, nonexistent users, and role assignment during login.
- Supervisor identification based on managerial, team-leader, director, chief-officer, and supervisor positions.
- Employee-profile retrieval, employee search, department and position retrieval, supervisor retrieval, employee existence checks, and employee-form data handling.
- Leave-history retrieval, pending-approval retrieval, leave counts, and rejection of leave requests with reversed dates or zero requested days.
- Overtime pay using the hourly rate multiplied by overtime hours and the 1.25 overtime multiplier.
- Gross-income calculation using the daily rate, days worked, and overtime pay.
- Exact SSS contribution values at representative salary brackets and bracket boundaries.
- PhilHealth employee-share calculations, including zero, negative, standard, high, and fractional salary inputs.
- Pag-IBIG contribution rates and the PHP 100 monthly employee-contribution cap.
- BIR withholding-tax calculations at representative monthly taxable-income brackets and boundary values.
- Total statutory-deduction consistency, fractional-value precision, and non-negative net-pay verification.
- Payroll-service calculations for SSS, PhilHealth, Pag-IBIG, withholding tax, overtime pay, late deductions, and holiday pay.
- Holiday-pay calculation using holiday type and recorded holiday attendance.
- Payroll-summary generation, monthly-summary generation, employee payroll-data retrieval, and payroll-transaction retrieval.
- Retrieval of actual work metrics, including days worked, overtime hours, and late minutes.
- Payslip generation, payslip-data retrieval, available payslip periods, employee payslips, and individual payslip information.
- PDF report generation for payslips, attendance reports, payroll summaries, and attendance timecards, including supported empty-data behavior.
- Dashboard-data structures for employee counts, attendance information, departments, payroll statistics, leave information, HR statistics, IT ticket counts, and administrator statistics.
- Email validation for valid, malformed, boundary, null, empty, SQL-injection-style, and XSS-style inputs.
- SSS, TIN, Pag-IBIG, and PhilHealth format validation, including segment lengths, separators, optional null or empty values, whitespace handling, alphabetic characters, and appended special characters.
- Validation error-message content and null-safety behavior across all supported validation methods.

**Known limitations or untested areas:**

Comprehensive automated JavaFX interface behavior, screen navigation, and complete end-to-end user workflows are outside the unit-test scope. PayrollCalculatorFactory strategy-selection behavior and all specialized EnhancedPayrollCalculator conditions do not have the same level of direct boundary coverage as the payroll-service and statutory-deduction calculations. Database-failure, connection-interruption, transaction-rollback, production-scale concurrency, and load-testing scenarios have limited or no automated coverage. Database-dependent retrieval tests use the configured test records; consequently, several such tests verify result availability, structure, and valid ranges rather than fixed record values. Direct integration with banks, government filing platforms, accounting systems, biometric devices, and other external services is outside the implemented unit-test scope.

**Unit Test Execution Confirmation:**

- **TRUE** - All documented unit tests were executed against the group's final codebase.
- **TRUE** - No failing unit tests remained during the final execution.

**Final execution result:**
211 distinct tests passed, with 0 failures, 0 errors, and 0 skipped tests. The Maven build completed successfully. Maven displayed 422 executions because the same 211 tests were executed through automatic discovery and repeated through the AllTests suite.

> **Update (security/QA remediation):** tests that require a live seeded MySQL database are now marked `@RequiresDatabase` and reported as skipped, not failed, when no database is reachable. `mvn clean verify` therefore passes on any machine; DB-dependent tests still run automatically when MySQL is up.

<img src="src/main/resources/images/iu testing.png" width="800"/>

## Troubleshooting

### Common Issues

1. **Maven not found**
   - Ensure Maven is installed and in your PATH
   - On Windows: Add Maven bin directory to PATH environment variable

2. **Database connection failed**
   - Verify MySQL is running
   - Check database credentials in `src/main/resources/db.properties`
   - Ensure database `payrollsystem_db_aoop` exists

3. **JavaFX runtime issues**
   - Ensure JavaFX dependencies are properly configured in pom.xml
   - Check Java version compatibility (Java 17+)

---

## Security & Quality Assurance (IAS Documentation)

This section is a living document maintained for the Information Assurance and Security (IAS) subject. It records known security flaws, logic weaknesses, quality findings, their assessed severity, and the remediation status for each. The full technical version is maintained in [`docs/QUALITY_GATE_REPORT.md`](docs/QUALITY_GATE_REPORT.md).

### Methodology

The project is assessed against a **release quality gate** framework (shift-left testing / DevSecOps). Each gate is a pass/fail check ordered from cheapest to most expensive:

| Gate | Check | Tooling (free / open source) |
|---|---|---|
| Secrets scan | Hardcoded credentials, tokens, keys | Manual review + SpotBugs `DMI_CONSTANT_DB_PASSWORD` |
| SAST | Static vulnerability patterns (SQLi, unsafe APIs) | SpotBugs + manual pattern review |
| SCA | Dependency CVEs | `mvn dependency:tree` + CVE review |
| Unit tests | Isolated logic tests + coverage | JUnit 5 + JaCoCo |
| Bug patterns | Resource leaks, null derefs, bad practices | SpotBugs (effort=Max) |
| Architecture | Layering violations (UI must not call JDBC) | ArchUnit + manual review |

### Findings Register

| ID | Category | Severity | Finding | Location | Status |
|---|---|---|---|---|---|
| SEC-01 | Secrets | High | Hardcoded DB credentials `root`/`password123` and plaintext `Password@123` | `util/ResetPassword.java` | **Fixed**: creds now come from env vars |
| SEC-02 | Secrets | Medium | SQL dumps ship plaintext demo passwords and `DEFAULT 'password123'` | `payrollsystem_db_aoop.sql`, `src/main/payrollsystem_db.sql` | **Fixed**: demo rows now store a BCrypt hash; rotate before real deployment |
| SEC-03 | SAST (SQLi) | Medium | SQL built by string concatenation; manual quote escaping incomplete | `DashboardDAO.searchPayslips`, `BaseDashboard.loadAccessRequests`, others | **Fixed**: all value sites now use `?` bindings; identifier site whitelist-validated |
| SEC-04 | SCA | High | `mysql-connector-j:8.0.33` affected by CVE-2023-22102 | `pom.xml` | **Fixed**: now at 26.10.0 (later Dependency-Check scan also cleared CVE-2025-30706 and 4 newer CPU CVEs) |
| SEC-05 | SCA | High | Transitive `protobuf-java:3.21.9` affected by CVE-2024-7254 (DoS) | via mysql-connector-j | **Fixed**: jar excluded entirely (X DevAPI protocol unused); cannot re-enter silently |
| SEC-06 | SCA | Medium | `javafx-web:17.0.2` bundles outdated WebKit engine | `pom.xml` | **Fixed**: JavaFX 21.0.6 LTS |
| SEC-07 | Auth logic | Low | Legacy plaintext password compare path kept for lazy upgrade to BCrypt | `AuthenticationServiceImpl.authenticate` | **Fixed**: plaintext fallback removed; unhashed rows rejected (rehash via `ResetPassword`) |
| SEC-08 | Error handling | Medium | `System.exit(0)` called inside FXML controller | `LoginController.handleClose/close` | **Fixed**: `Platform.exit()` |
| SEC-09 | Logging | Medium | `slf4j-nop` silences all logging; ~230 `System.out/err` prints; no audit trail | `pom.xml`, codebase-wide | **Fixed**: slf4j-simple active; print sites migrated to SLF4J loggers |
| LOG-01 | Tests | High | DB-dependent tests masquerade as unit tests; suite fails without live MySQL | `service/*Test.java` | **Fixed**: `@RequiresDatabase` gating; suite is green with or without DB |
| LOG-02 | Coverage | Medium | No coverage measurement or gate (no JaCoCo) | `pom.xml` | **Fixed**: JaCoCo report + ratchet floor (now 4%) |
| QUA-01 | Lint | Medium | No Checkstyle/PMD/Spotless; compiler `-Xlint:none` suppresses all warnings | `pom.xml` | **Fixed**: Checkstyle (report-only) + `-Xlint:all` |
| QUA-02 | Bug patterns | Medium | 546 SpotBugs findings: 87 resource-leak, 99 generic catches, 61 dead methods, correctness issues | codebase-wide | **Fixed**: 0 findings at Medium threshold; SpotBugs gate is blocking |
| ARC-01 | Architecture | High | `BaseDashboard.java` is a 16,040-line class doing direct JDBC from the UI layer | `ui/BaseDashboard.java` | Fixed: all `java.sql.*` purged from the UI layer into `DashboardDAO`/`DashboardDataService` and typed DAOs; `uiLayerDoesNotUseJdbc` ArchUnit rule enabled and green. Class also split into 13 per-feature `*Views` classes, `BaseDashboard` now ~2,900 lines |
| ARC-02 | Architecture | Medium | `MySQLDatabaseConnection` (1,690 lines) mixes connection mgmt, DDL migration, and queries | `database/MySQLDatabaseConnection.java` | Fixed: shrunk to 93 lines (connection lifecycle); DDL in `SchemaMigrator`, queries in `AttendanceDAO(Impl)` and the typed DAO impls |
| OPS-05 | SCA | Low | OWASP Dependency-Check wired but skipped; dependencies never scanned for CVEs | `pom.xml`, CI | **Fixed**: `NVD_API_KEY` secret configured; first scan flagged 6 deps at CVSS >= 7, all upgraded/removed; 2 documented suppressions in `dependency-check-suppressions.xml`; gate is green and runs in CI |

### Key Detail

**SQL injection exposure (SEC-03).** At baseline, ~15 sites built SQL by concatenation; callers passed `LocalDate` objects and ComboBox selections (not free text), so practical exploitability was low, but the pattern was unsafe. **Resolved**: all value sites now bind via `PreparedStatement` `?` parameters, and the one identifier site (`runDbTableOp`) validates against an operation/table-name whitelist.

**Authentication (SEC-07, resolved).** Login uses BCrypt (`$2a$` hashes) with `checkpw` only. Legacy plaintext rows are rejected with an error log; rehash them with the `ResetPassword` utility before rolling this out on a DB that still has unhashed rows.

**Test architecture (LOG-01).** 213 test executions: all pass standalone; 43 require a seeded MySQL instance and are cleanly skipped by `@RequiresDatabase` when no database is reachable.

### Remediation Log

| Date | IDs | Action |
|---|---|---|
| Baseline audit | all | 15 findings documented; 408-test suite had 14 DB-dependent failures |
| Remediation pass 1 | SEC-01, SEC-03, SEC-04, SEC-05, SEC-06, SEC-08, LOG-01, LOG-02, QUA-01 | Credentials externalized; SQLi sites parameterized; CVE deps upgraded; `System.exit` removed; `@RequiresDatabase` test gating; JaCoCo + Checkstyle + SpotBugs/FindSecBugs + CycloneDX + ArchUnit wired into `quality` profile; GitHub Actions CI added |
| Remediation pass 2 | SEC-02, SEC-09, QUA-02 | Demo passwords BCrypt-hashed in SQL dumps; ~230 `System.out/err` sites migrated to SLF4J; 309 SpotBugs findings burned to 0 (JDBC try-with-resources, logged catches, dead code removal, defensive copies, documented `@SuppressFBWarnings`/`excludeFilter` for intentional patterns); quality CI job is now a blocking gate |
| Remediation pass 3 | ARC-01, ARC-02 | All `java.sql.*` purged from the UI layer: ~25 JDBC regions in `BaseDashboard` moved into `DashboardDAO` (exposed via `DashboardDataService`) and typed DAOs; `MySQLDatabaseConnection` split into connection lifecycle (93 lines) + `SchemaMigrator` (DDL) + `AttendanceDAO(Impl)` (queries); DAO row maps now return `java.time` types; `SystemMonitorService` extracted; `uiLayerDoesNotUseJdbc` ArchUnit rule enabled and green |
| Remediation pass 4 | OPS-05 | First OWASP Dependency-Check scan ran with `NVD_API_KEY`; 6 vulnerable deps at CVSS >= 7 remediated: `sqlite-jdbc` 3.55.0.0 (runtime scope), `mysql-connector-j` 26.10.0, `protobuf-java` excluded (X DevAPI unused), `jasperreports` 6.21.5, `jackson` 2.23.1, `commons-beanutils` 1.11.0; 2 documented suppressions in `dependency-check-suppressions.xml`; OSS Index analyzer disabled (anonymous access now 401) |
| Remediation pass 5 | ARC-01 residual | `BaseDashboard` god-class split complete: 16,040 -> ~2,900 lines (shell: navigation, shared helpers, delegates) plus 13 package-private `*Views` classes per feature area; private host members used by moved code promoted to package-private; SpotBugs fix (`BC_VACUOUS_INSTANCEOF`); unused imports pruned. No behavior change |
| Remediation pass 6 | SEC-07, QUA-04, cleanup | Plaintext auth fallback removed (unhashed rows rejected; use `ResetPassword` to migrate). 84 new unit tests: `LeaveRequestValidator` (99% coverage) + employee model (~60-80%); line coverage 2.4% -> 4.1%, JaCoCo floor raised to 4%. `sqlite-jdbc` dependency deleted (unused). `ResetPassword` migrated to SLF4J. jasperreports 7.x evaluated and deferred (breaking JRXML schema change, no OSS legacy loader); CVE-2025-10492 suppression stands |

### How to Run the Gates

```bash
# Default build: compile, unit tests, coverage floor. Always green.
# DB-dependent tests self-skip when no MySQL is reachable.
mvn clean verify

# Full quality gates: SAST, lint, bug patterns, SBOM.
# All green: 0 SpotBugs findings, 0 Checkstyle violations.
mvn verify -Pquality -DskipTests

# Dependency CVE scan (active with NVD_API_KEY; also runs in CI via repo secret):
NVD_API_KEY=<key> mvn verify -Pquality -Dowasp.dc.skip=false
```

Evidence artifacts land in `target/`: `surefire-reports/`, `site/jacoco/`, `spotbugsXml.xml`, `checkstyle-result.xml`, `bom.json`/`bom.xml`, `dependency-check-report.html`. CI runs both jobs on every push/PR (`.github/workflows/ci.yml`).

SonarCloud aggregate dashboard (gate 23): `mvn verify sonar:sonar -Psonar` with `SONAR_TOKEN` set, or automatic in CI once the `SONAR_TOKEN` repo secret exists. Dashboard: `sonarcloud.io/dashboard?id=MGALARIO_payroll-ci-cd-practice`.
