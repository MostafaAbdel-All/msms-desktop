package com.msms.service;

import com.msms.model.AdvanceAndPayroll;
import com.msms.model.DailyAttendance;
import com.msms.model.Worker;
import java.util.List;

public class PayrollService {

    public static final double STANDARD_DAILY_HOURS = 8.0;
    public static final double OVERTIME_MULTIPLIER = 1.5;

    public double calculateBasePay(Worker worker, double totalRegularHours) {
        if (worker == null || totalRegularHours <= 0) {
            return 0.0;
        }
        double hourlyRate = worker.getDailyWage() / STANDARD_DAILY_HOURS;
        return hourlyRate * totalRegularHours;
    }

    public double calculateOvertimePay(Worker worker, double totalOvertimeHours) {
        if (worker == null || totalOvertimeHours <= 0) {
            return 0.0;
        }
        double hourlyRate = worker.getDailyWage() / STANDARD_DAILY_HOURS;
        return hourlyRate * OVERTIME_MULTIPLIER * totalOvertimeHours;
    }

    public double calculateUnpaidAdvances(List<AdvanceAndPayroll> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return 0.0;
        }
        double totalAdvances = 0.0;
        for (AdvanceAndPayroll item : transactions) {
            if (item != null && !item.isPaid()) {
                totalAdvances += item.getAmount();
            }
        }
        return totalAdvances;
    }

    public double calculateNetSalary(
            Worker worker,
            List<DailyAttendance> attendanceList,
            List<AdvanceAndPayroll> transactions
    ) {
        if (worker == null) {
            return 0.0;
        }
        double regularHours = 0.0;
        double overtimeHours = 0.0;

        if (attendanceList != null) {
            for (DailyAttendance att : attendanceList) {
                if (att != null) {
                    regularHours += att.getHoursWorked();
                    overtimeHours += att.getOvertimeHours();
                }
            }
        }

        double grossPay = calculateBasePay(worker, regularHours)
                + calculateOvertimePay(worker, overtimeHours);
        double advances = calculateUnpaidAdvances(transactions);

        return Math.max(0.0, grossPay - advances);
    }
}