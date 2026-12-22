package com.motorph.payroll;

import com.motorph.payroll.service.*;
import com.motorph.payroll.service.impl.PhilippineDeductionCalculatorTest;
import com.motorph.payroll.util.ValidationUtilTest;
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
    DashboardDataServiceTest.class
})
public class AllTests {}
