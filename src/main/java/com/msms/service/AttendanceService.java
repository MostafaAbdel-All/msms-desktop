package com.msms.service;

import com.msms.model.DailyAttendance;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Task 2.3 - worker deployment, regular/overtime hours, attendance validation. */
public class AttendanceService {

    public static final double REGULAR_DAY_HOURS = 8.0;
    public static final double MAX_HOURS_PER_DAY = 24.0;
    public static final Set<String> VALID_STATUSES = Set.of("PRESENT", "ABSENT", "LATE", "LEAVE");

    /** Regular hours (capped at 8). */
    public double calculateRegularHours(double hoursWorked) {
        if (hoursWorked <= 0) return 0;
        return Math.min(hoursWorked, REGULAR_DAY_HOURS);
    }

    /** Overtime hours (anything above 8). */
    public double calculateOvertimeHours(double hoursWorked) {
        return Math.max(0, hoursWorked - REGULAR_DAY_HOURS);
    }

    /** Returns an error message, or null if the record is valid. */
    public String validate(DailyAttendance a) {
        if (a == null) return "Attendance record is null";
        if (a.getWorkerId() <= 0) return "Worker is required";
        if (a.getFactoryId() <= 0) return "Factory is required";
        if (a.getWorkDate() == null || a.getWorkDate().isBlank()) return "Work date is required";
        try {
            LocalDate.parse(a.getWorkDate().trim());
        } catch (DateTimeParseException e) {
            return "Work date must be in yyyy-MM-dd format";
        }
        String status = normalizeStatus(a.getStatus());
        if (status == null || !VALID_STATUSES.contains(status))
            return "Status must be one of " + VALID_STATUSES;
        double hours = a.getHoursWorked();
        if (Double.isNaN(hours) || hours < 0 || hours > MAX_HOURS_PER_DAY)
            return "Hours worked must be between 0 and " + MAX_HOURS_PER_DAY;
        if ((status.equals("ABSENT") || status.equals("LEAVE")) && hours > 0)
            return "A worker who is " + status + " cannot have hours worked";
        if ((status.equals("PRESENT") || status.equals("LATE")) && hours <= 0)
            return "A worker who is " + status + " must have hours worked";
        return null;
    }

    public boolean isValid(DailyAttendance a) { return validate(a) == null; }

    /** Prevents recording the same worker twice on the same day. */
    public boolean isDuplicate(List<DailyAttendance> existing, DailyAttendance a) {
        if (existing == null || a == null) return false;
        for (DailyAttendance e : existing) {
            if (e.getWorkerId() == a.getWorkerId()
                    && sameDate(e.getWorkDate(), a.getWorkDate())
                    && (a.getId() == 0 || e.getId() != a.getId())) return true;
        }
        return false;
    }

    /** Workers deployed to a given factory on a given date. */
    public List<DailyAttendance> getDeployment(List<DailyAttendance> all, int factoryId, String date) {
        List<DailyAttendance> result = new ArrayList<>();
        if (all == null) return result;
        for (DailyAttendance a : all) {
            if (a.getFactoryId() == factoryId && sameDate(a.getWorkDate(), date)) result.add(a);
        }
        return result;
    }

    /** Number of workers present (PRESENT or LATE) on a given date. */
    public int countPresent(List<DailyAttendance> all, String date) {
        int count = 0;
        if (all == null) return 0;
        for (DailyAttendance a : all) {
            if (sameDate(a.getWorkDate(), date) && isPresent(a)) count++;
        }
        return count;
    }

    /** true if the worker actually attended (PRESENT or LATE). */
    public boolean isPresent(DailyAttendance a) {
        String s = normalizeStatus(a.getStatus());
        return "PRESENT".equals(s) || "LATE".equals(s);
    }

    public double totalHours(List<DailyAttendance> records) {
        double sum = 0;
        if (records == null) return 0;
        for (DailyAttendance a : records) sum += Math.max(0, a.getHoursWorked());
        return sum;
    }

    public double totalOvertimeHours(List<DailyAttendance> records) {
        double sum = 0;
        if (records == null) return 0;
        for (DailyAttendance a : records) sum += calculateOvertimeHours(a.getHoursWorked());
        return sum;
    }

    static String normalizeStatus(String status) {
        return status == null ? null : status.trim().toUpperCase();
    }

    private static boolean sameDate(String d1, String d2) {
        if (d1 == null || d2 == null) return false;
        return Objects.equals(d1.trim(), d2.trim());
    }
}
