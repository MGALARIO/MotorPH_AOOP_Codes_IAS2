package com.motorph.payroll.util;

/**
 * Interface for computing Philippine government-mandated payroll deductions.
 */
public interface DeductionCalculator {

    /** Returns SSS deduction for the given basic salary. */
    double calculateSSS(double basicSalary);

    /** Returns PhilHealth deduction for the given basic salary. */
    double calculatePhilHealth(double basicSalary);

    /** Returns Pag-IBIG deduction for the given basic salary. */
    double calculatePagIbig(double basicSalary);

    /** Returns withholding tax for the given taxable income. */
    double calculateTax(double taxableIncome);

    /**
     * Returns total mandatory deductions (SSS + PhilHealth + Pag-IBIG + tax).
     * Tax is computed on (grossSalary - SSS - PhilHealth - Pag-IBIG).
     */
    default double calculateTotal(double grossSalary) {
        double sss        = calculateSSS(grossSalary);
        double philhealth = calculatePhilHealth(grossSalary);
        double pagibig    = calculatePagIbig(grossSalary);
        double tax        = calculateTax(grossSalary - sss - philhealth - pagibig);
        return sss + philhealth + pagibig + tax;
    }
}
