package com.motorph.payroll.service.impl;

import com.motorph.payroll.model.employee.Employee;
import com.motorph.payroll.model.employee.Manager;
import com.motorph.payroll.util.PayrollCalculator;

/**
 * Factory that selects the correct PayrollCalculator implementation at runtime.
 */
public final class PayrollCalculatorFactory {

    private PayrollCalculatorFactory() {}

    /**
     * Returns the appropriate calculator for the given employee.
     * Managers use EnhancedPayrollCalculator (progressive tax + allowances).
     * All other employees use StandardPayrollCalculator (official PH government schedules).
     */
    public static PayrollCalculator getCalculator(Employee employee) {
        if (employee instanceof Manager) {
            return new EnhancedPayrollCalculator();
        }
        return new StandardPayrollCalculator(new PhilippineDeductionCalculator());
    }

    /**
     * Resolves by employee type name string instead of an object.
     */
    public static PayrollCalculator getCalculator(String employeeTypeName) {
        if ("Manager".equalsIgnoreCase(employeeTypeName)) {
            return new EnhancedPayrollCalculator();
        }
        return new StandardPayrollCalculator(new PhilippineDeductionCalculator());
    }
}
