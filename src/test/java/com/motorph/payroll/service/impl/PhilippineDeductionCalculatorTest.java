package com.motorph.payroll.service.impl;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PhilippineDeductionCalculatorTest {

    private final PhilippineDeductionCalculator calculator = new PhilippineDeductionCalculator();

    // === SSS Calculation Tests ===

    @Test
    public void testCalculateSSS_MinimumSalary_ReturnsMinimumContribution() {
        // Salary at the bottom bracket: ≤ 3250 → ₱135 employee share
        double result = calculator.calculateSSS(3250);
        assertEquals(135.0, result, 0.01);
    }

    @Test
    public void testCalculateSSS_MidRangeSalary_ReturnsCorrectContribution() {
        // Salary 15000: within bracket ≤ 15250 → ₱675 employee share
        double result = calculator.calculateSSS(15000);
        assertEquals(675.0, result, 0.01);
    }

    @Test
    public void testCalculateSSS_MaximumSalary_ReturnsMaximumContribution() {
        // Salary above ₱29,250: maximum SSS employee share is ₱1,350
        double result = calculator.calculateSSS(30000);
        assertEquals(1350.0, result, 0.01);
    }

    @Test
    public void testCalculateSSS_SalaryAtLastTierBoundary_ReturnsCorrectContribution() {
        // ₱29,250 is the last tier before the maximum bracket
        double result = calculator.calculateSSS(29250);
        assertEquals(1305.0, result, 0.01);
    }

    @Test
    public void testCalculateSSS_SalaryJustAboveLastTier_ReturnsMaximum() {
        // ₱29,251 falls into the max bracket → ₱1,350
        double result = calculator.calculateSSS(29251);
        assertEquals(1350.0, result, 0.01);
    }

    // === PhilHealth Calculation Tests ===
    // 2025 rate: 5% total, employee share = 2.5% of basic salary

    @Test
    public void testCalculatePhilHealth_BasicSalary_ReturnsTwoPointFivePercent() {
        // 20000 * 0.025 = 500 (employee share)
        double result = calculator.calculatePhilHealth(20000);
        assertEquals(500.0, result, 0.01);
    }

    @Test
    public void testCalculatePhilHealth_ZeroSalary_ReturnsZero() {
        double result = calculator.calculatePhilHealth(0);
        assertEquals(0.0, result, 0.01);
    }

    @Test
    public void testCalculatePhilHealth_HighSalary_ReturnsCorrectEmployeeShare() {
        // 50000 * 0.025 = 1250 (employee share)
        double result = calculator.calculatePhilHealth(50000);
        assertEquals(1250.0, result, 0.01);
    }

    @Test
    public void testCalculatePhilHealth_NegativeSalary_ReturnsZero() {
        // Negative salary should return 0 (no negative deductions)
        double result = calculator.calculatePhilHealth(-1000);
        assertEquals(0.0, result, 0.01);
    }

    // === Pag-IBIG Calculation Tests ===
    // Rate: 1% for salary ≤ ₱1,500; 2% for salary > ₱1,500, capped at ₱100/month

    @Test
    public void testCalculatePagIbig_LowSalary_ReturnsOnePercent() {
        // Salary ≤ ₱1,500 uses 1% rate: 1500 * 0.01 = 15
        double result = calculator.calculatePagIbig(1500);
        assertEquals(15.0, result, 0.01);
    }

    @Test
    public void testCalculatePagIbig_BelowCap_ReturnsTwoPercent() {
        // Salary ₱2,000: 2000 * 0.02 = 40 (below ₱100 cap)
        double result = calculator.calculatePagIbig(2000);
        assertEquals(40.0, result, 0.01);
    }

    @Test
    public void testCalculatePagIbig_AtCapBoundary_ReturnsOneHundred() {
        // Salary ₱5,000: 5000 * 0.02 = 100 (exactly at the cap)
        double result = calculator.calculatePagIbig(5000);
        assertEquals(100.0, result, 0.01);
    }

    @Test
    public void testCalculatePagIbig_AboveCap_ReturnsCappedAtOneHundred() {
        // Salary ₱20,000: 20000 * 0.02 = 400, but capped at ₱100
        double result = calculator.calculatePagIbig(20000);
        assertEquals(100.0, result, 0.01);
    }

    @Test
    public void testCalculatePagIbig_HighSalary_ReturnsCappedAtOneHundred() {
        // Salary ₱50,000: 50000 * 0.02 = 1000, capped at ₱100
        double result = calculator.calculatePagIbig(50000);
        assertEquals(100.0, result, 0.01);
    }

    @Test
    public void testCalculatePagIbig_ZeroSalary_ReturnsZero() {
        double result = calculator.calculatePagIbig(0);
        assertEquals(0.0, result, 0.01);
    }

    @Test
    public void testCalculatePagIbig_NegativeSalary_ReturnsZero() {
        // Negative salary should return 0 (no negative deductions)
        double result = calculator.calculatePagIbig(-1000);
        assertEquals(0.0, result, 0.01);
    }

    // === BIR Withholding Tax Calculation Tests (TRAIN Law monthly brackets) ===

    @Test
    public void testCalculateTax_BelowTaxableThreshold_ReturnsZero() {
        // Monthly taxable income ≤ ₱20,833 is tax-exempt
        double result = calculator.calculateTax(20000);
        assertEquals(0.0, result, 0.01);
    }

    @Test
    public void testCalculateTax_AtThresholdBoundary_ReturnsZero() {
        // ₱20,833 is exactly the tax-exempt ceiling
        double result = calculator.calculateTax(20833);
        assertEquals(0.0, result, 0.01);
    }

    @Test
    public void testCalculateTax_FirstBracket_ReturnsTwentyPercent() {
        // Bracket: ₱20,833–₱33,333 → 20% of excess over ₱20,833
        // (25000 - 20833) * 0.20 = 4167 * 0.20 = 833.40
        double result = calculator.calculateTax(25000);
        assertEquals(833.4, result, 0.01);
    }

    @Test
    public void testCalculateTax_SecondBracket_ReturnsCorrectTax() {
        // Bracket: ₱33,333–₱66,667 → ₱2,500 + 25% of excess over ₱33,333
        // 2500 + (50000 - 33333) * 0.25 = 2500 + 4166.75 = 6666.75
        double result = calculator.calculateTax(50000);
        assertEquals(6666.75, result, 0.01);
    }

    @Test
    public void testCalculateTax_ThirdBracket_ReturnsCorrectTax() {
        // Bracket: ₱66,667–₱166,667 → ₱10,833 + 30% of excess over ₱66,667
        // 10833 + (100000 - 66667) * 0.30 = 10833 + 9999.90 = 20832.90
        double result = calculator.calculateTax(100000);
        assertEquals(20832.9, result, 0.01);
    }

    @Test
    public void testCalculateTax_FourthBracket_ReturnsCorrectTax() {
        // Bracket: ₱166,667–₱666,667 → ₱40,833 + 32% of excess over ₱166,667
        // 40833 + (200000 - 166667) * 0.32 = 40833 + 10666.56 = 51499.56
        double result = calculator.calculateTax(200000);
        assertEquals(51499.56, result, 0.01);
    }

    @Test
    public void testCalculateTax_HighestBracket_ReturnsCorrectTax() {
        // Bracket: above ₱666,667 → ₱200,833 + 35% of excess over ₱666,667
        // 200833 + (700000 - 666667) * 0.35 = 200833 + 11666.55 = 212499.55
        double result = calculator.calculateTax(700000);
        assertEquals(212499.55, result, 0.01);
    }

    @Test
    public void testCalculateTax_NegativeTaxableIncome_ReturnsZero() {
        // Negative taxable income falls in the zero-tax bracket
        double result = calculator.calculateTax(-1000);
        assertEquals(0.0, result, 0.01);
    }

    // === Total Deductions Test ===

    @Test
    public void testCalculateTotal_AllDeductions_ReturnsCorrectTotal() {
        // Verify calculateTotal matches manual sum of components for salary ₱20,000:
        // SSS=900, PhilHealth=500, PagIbig=100, Taxable=18500, Tax=0 → Total=1500
        double salary = 20000;
        double sss = calculator.calculateSSS(salary);           // 900
        double philhealth = calculator.calculatePhilHealth(salary); // 500
        double pagibig = calculator.calculatePagIbig(salary);   // 100
        double taxable = salary - sss - philhealth - pagibig;   // 18500
        double tax = calculator.calculateTax(taxable);          // 0
        double expected = sss + philhealth + pagibig + tax;     // 1500
        assertEquals(expected, calculator.calculateTotal(salary), 0.01);
        assertEquals(1500.0, expected, 0.01);
    }

    // === Rounding Error Tests ===
    // These tests verify precision with fractional amounts and cumulative calculations

    @Test
    public void testPayrollRoundingErrors_FractionalSalary_TaxPrecision() {
        // Tax with a fractional salary should maintain precision
        // (25000.50 - 20833) * 0.20 = 4167.50 * 0.20 = 833.50
        double result = calculator.calculateTax(25000.50);
        double expected = (25000.50 - 20833) * 0.20;
        assertEquals(expected, result, 0.001);
    }

    @Test
    public void testPayrollRoundingErrors_PhilHealthFractionalSalary_PrecisionMaintained() {
        // PhilHealth on a fractional salary: 33333.33 * 0.025 = 833.33325
        double salary = 33333.33;
        double result = calculator.calculatePhilHealth(salary);
        assertEquals(salary * 0.025, result, 0.001);
    }

    @Test
    public void testPayrollRoundingErrors_PagIbigCapBoundary_ExactlyOneHundred() {
        // At exactly ₱5,000 salary: 5000 * 0.02 = 100.00 (the cap threshold)
        double result = calculator.calculatePagIbig(5000);
        assertEquals(100.0, result, 0.001);
    }

    @Test
    public void testPayrollRoundingErrors_TotalDeductionsConsistency_MultipleSalaries() {
        // calculateTotal must equal sum of individual components across different salaries
        double[] salaries = {10000, 20000, 50000, 100000};
        for (double salary : salaries) {
            double sss = calculator.calculateSSS(salary);
            double ph = calculator.calculatePhilHealth(salary);
            double pi = calculator.calculatePagIbig(salary);
            double taxable = salary - sss - ph - pi;
            double tax = calculator.calculateTax(taxable);
            double expected = sss + ph + pi + tax;
            assertEquals(expected, calculator.calculateTotal(salary), 0.001);
        }
    }

    @Test
    public void testPayrollRoundingErrors_NetPayNotNegative_PositiveSalaries() {
        // Net pay (salary minus total deductions) must never be negative for valid salaries
        double[] salaries = {10000, 20000, 50000, 100000};
        for (double salary : salaries) {
            double netPay = salary - calculator.calculateTotal(salary);
            assertTrue(netPay >= 0, "Net pay should not be negative for salary: " + salary);
        }
    }

    @Test
    public void testPayrollRoundingErrors_CumulativeCalculation_PrecisionMaintained() {
        // Cumulative step-by-step calculation must match calculateTotal exactly
        double salary = 25000;
        double sss = calculator.calculateSSS(salary);
        double philhealth = calculator.calculatePhilHealth(salary);
        double pagibig = calculator.calculatePagIbig(salary);
        double taxable = salary - sss - philhealth - pagibig;
        double tax = calculator.calculateTax(taxable);
        double total = sss + philhealth + pagibig + tax;
        assertEquals(total, calculator.calculateTotal(salary), 0.000001);
    }

    // === Negative / Edge Case Tests ===

    @Test
    public void testCalculateSSS_NegativeSalary_ReturnsMinimumContribution() {
        // Negative salary falls in the lowest SSS bracket (≤ 3250) → ₱135
        double result = calculator.calculateSSS(-1000);
        assertEquals(135.0, result, 0.01);
    }
}
