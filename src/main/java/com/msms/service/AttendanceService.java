package com.msms.service;

import com.msms.model.DailyAttendance;
import java.util.List;

public class AttendanceService {

    public static final double STANDARD_DAILY_HOURS = 8.0;

    public double calculateOvertimeHours(double hoursWorked) {
        if (hoursWorked <= STANDARD_DAILY_HOURS) {
            return 0.0;
        }
        return hoursWorked - STANDARD_DAILY_HOURS;
    }

    public boolean isValidAttendance(DailyAttendance attendance) {
        if (attendance == null) {
            return false;
        }
        return attendance.getWorkerId() > 0
                && attendance.getFactoryId() > 0
                && attendance.getHoursWorked() >= 0
                && attendance.getOvertimeHours() >= 0;
    }

    public double calculateTotalWorkedHours(List<DailyAttendance> records) {
        if (records == null || records.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (DailyAttendance record : records) {
            if (record != null) {
                total += record.getHoursWorked() + record.getOvertimeHours();
            }
        }
        return total;
    }
}