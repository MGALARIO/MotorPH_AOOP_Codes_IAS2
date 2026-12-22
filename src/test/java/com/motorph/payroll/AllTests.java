package com.motorph.payroll;

import com.motorph.payroll.model.employee.EmployeeModelTest;
import com.motorph.payroll.service.*;
import com.motorph.payroll.service.impl.PhilippineDeductionCalculatorTest;
import com.motorph.payroll.util.ValidationUtilTest;
import com.motorph.payroll.validation.LeaveRequestValidatorTest;
import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
    AuthenticationServiceTest.class,
    ValidationUtilTest.class,
    PhilippineDeductionCalculatorTest.class,
    EmployeeServiceTest.class,
    ReportServiceTest.class,
    LeaveManagementServiceTest.class,
    PayslipServiceTest.class,
    PayrollServiceTest.class,
    DashboardDataServiceTest.class,
    EmployeeModelTest.class,
    LeaveRequestValidatorTest.class
})
public class AllTests {}
