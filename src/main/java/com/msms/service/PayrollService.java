package com.msms.service;

import com.msms.model.DailyAttendance;
import com.msms.model.Worker;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Task 2.4 - gross pay, advances, penalties and net salary. */
public class PayrollService {

    public static final double OVERTIME_MULTIPLIER = 1.5;

    private final AttendanceService attendanceService = new AttendanceService();

    /** Hourly rate = daily wage / regular day hours. */
    public double hourlyRate(Worker w) {
        if (w == null) throw new IllegalArgumentException("Worker is required");
        return w.getDailyWage() / AttendanceService.REGULAR_DAY_HOURS;
    }

    /** Gross pay (before deductions) for one worker's attendance records. */
    public double calculateGrossPay(Worker w, List<DailyAttendance> records) {
        double rate = hourlyRate(w);
        double gross = 0;
        if (records == null) return 0;
        for (DailyAttendance a : records) {
            if (a.getWorkerId() != w.getId()) continue;
            if (!attendanceService.isPresent(a)) continue; // ABSENT / LEAVE are unpaid
            double regular = attendanceService.calculateRegularHours(a.getHoursWorked());
            double overtime = attendanceService.calculateOvertimeHours(a.getHoursWorked());
            gross += regular * rate + overtime * rate * OVERTIME_MULTIPLIER;
        }
        return round(gross);
    }

    /** Net salary = gross - advances - penalties (never below zero). */
    public double calculateNetSalary(double grossPay, double advanceAmount, double penalties) {
        if (grossPay < 0) throw new IllegalArgumentException("Gross pay cannot be negative");
        if (advanceAmount < 0 || penalties < 0)
            throw new IllegalArgumentException("Advances and penalties cannot be negative");
        return round(Math.max(0, grossPay - advanceAmount - penalties));
    }

    public double calculateNetSalary(Worker w, List<DailyAttendance> records,
                                     double advanceAmount, double penalties) {
        return calculateNetSalary(calculateGrossPay(w, records), advanceAmount, penalties);
    }

    /** Amount still owed by the worker when the salary can't cover advances + penalties. */
    public double remainingAdvance(double grossPay, double advanceAmount, double penalties) {
        return round(Math.max(0, advanceAmount + penalties - grossPay));
    }

    static double round(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
