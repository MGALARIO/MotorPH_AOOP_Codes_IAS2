package com.motorph.payroll.service.impl;

import com.motorph.payroll.util.DeductionCalculator;

/**
 * Computes Philippine government payroll deductions (SSS, PhilHealth, Pag-IBIG, BIR).
 */
public class PhilippineDeductionCalculator implements DeductionCalculator {

    @Override
    public double calculateSSS(double basicSalary) {
        if (basicSalary <= 3250) return 135;
        else if (basicSalary <= 3750) return 157.5;
        else if (basicSalary <= 4250) return 180;
        else if (basicSalary <= 4750) return 202.5;
        else if (basicSalary <= 5250) return 225;
        else if (basicSalary <= 5750) return 247.5;
        else if (basicSalary <= 6250) return 270;
        else if (basicSalary <= 6750) return 292.5;
        else if (basicSalary <= 7250) return 315;
        else if (basicSalary <= 7750) return 337.5;
        else if (basicSalary <= 8250) return 360;
        else if (basicSalary <= 8750) return 382.5;
        else if (basicSalary <= 9250) return 405;
        else if (basicSalary <= 9750) return 427.5;
        else if (basicSalary <= 10250) return 450;
        else if (basicSalary <= 10750) return 472.5;
        else if (basicSalary <= 11250) return 495;
        else if (basicSalary <= 11750) return 517.5;
        else if (basicSalary <= 12250) return 540;
        else if (basicSalary <= 12750) return 562.5;
        else if (basicSalary <= 13250) return 585;
        else if (basicSalary <= 13750) return 607.5;
        else if (basicSalary <= 14250) return 630;
        else if (basicSalary <= 14750) return 652.5;
        else if (basicSalary <= 15250) return 675;
        else if (basicSalary <= 15750) return 697.5;
        else if (basicSalary <= 16250) return 720;
        else if (basicSalary <= 16750) return 742.5;
        else if (basicSalary <= 17250) return 765;
        else if (basicSalary <= 17750) return 787.5;
        else if (basicSalary <= 18250) return 810;
        else if (basicSalary <= 18750) return 832.5;
        else if (basicSalary <= 19250) return 855;
        else if (basicSalary <= 19750) return 877.5;
        else if (basicSalary <= 20250) return 900;
        else if (basicSalary <= 20750) return 922.5;
        else if (basicSalary <= 21250) return 945;
        else if (basicSalary <= 21750) return 967.5;
        else if (basicSalary <= 22250) return 990;
        else if (basicSalary <= 22750) return 1012.5;
        else if (basicSalary <= 23250) return 1035;
        else if (basicSalary <= 23750) return 1057.5;
        else if (basicSalary <= 24250) return 1080;
        else if (basicSalary <= 24750) return 1102.5;
        else if (basicSalary <= 25250) return 1125;
        else if (basicSalary <= 25750) return 1147.5;
        else if (basicSalary <= 26250) return 1170;
        else if (basicSalary <= 26750) return 1192.5;
        else if (basicSalary <= 27250) return 1215;
        else if (basicSalary <= 27750) return 1237.5;
        else if (basicSalary <= 28250) return 1260;
        else if (basicSalary <= 28750) return 1282.5;
        else if (basicSalary <= 29250) return 1305;
        else return 1350;
    }

    @Override
    public double calculatePhilHealth(double basicSalary) {
        if (basicSalary <= 0) return 0.0;
        return basicSalary * 0.025; // Employee share: 2.5% (2025 PhilHealth rate: 5% total, equally shared)
    }

    @Override
    public double calculatePagIbig(double basicSalary) {
        if (basicSalary <= 0) return 0.0;
        if (basicSalary <= 1500) return basicSalary * 0.01; // 1% for salary ≤ ₱1,500
        return Math.min(basicSalary * 0.02, 100.0); // 2% capped at ₱100/month
    }

    @Override
    public double calculateTax(double taxableIncome) {
        if (taxableIncome <= 20833) return 0;
        else if (taxableIncome <= 33333) return (taxableIncome - 20833) * 0.20;
        else if (taxableIncome <= 66667) return 2500 + (taxableIncome - 33333) * 0.25;
        else if (taxableIncome <= 166667) return 10833 + (taxableIncome - 66667) * 0.30;
        else if (taxableIncome <= 666667) return 40833 + (taxableIncome - 166667) * 0.32;
        else return 200833 + (taxableIncome - 666667) * 0.35;
    }
}
