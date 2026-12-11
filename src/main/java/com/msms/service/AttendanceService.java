package com.msms.service;

import com.msms.dao.DailyAttendanceDAO;
import com.msms.model.DailyAttendance;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class AttendanceService {

    private final DailyAttendanceDAO attendanceDAO;

    public AttendanceService() {
        this.attendanceDAO = new DailyAttendanceDAO();
    }

    private void normalizeAndValidate(DailyAttendance attendance, boolean requireId) {
        if (attendance == null) {
            throw new IllegalArgumentException("Attendance record cannot be null.");
        }
        if (requireId && attendance.getId() <= 0) {
            throw new IllegalArgumentException("Invalid attendance record ID.");
        }
        if (attendance.getWorkerId() <= 0) {
            throw new IllegalArgumentException("Invalid worker ID for attendance record.");
        }
        if (attendance.getFactoryId() <= 0) {
            throw new IllegalArgumentException("Invalid factory ID for attendance record.");
        }
        if (attendance.getAttendanceDate() == null) {
            attendance.setAttendanceDate(LocalDate.now());
        }

        String status = (attendance.getStatus() == null || attendance.getStatus().isBlank())
                ? "PRESENT"
                : attendance.getStatus().trim().toUpperCase(Locale.ROOT);
        attendance.setStatus(status);

        double overtime = Math.max(0.0, attendance.getOvertimeHours());
        if ("ABSENT".equals(status) || "LEAVE".equals(status)) {
            overtime = 0.0;
        }
        attendance.setOvertimeHours(overtime);

        if (attendance.getNotes() != null) {
            attendance.setNotes(attendance.getNotes().trim());
        }
    }

    public boolean recordAttendance(DailyAttendance attendance) throws SQLException {
        normalizeAndValidate(attendance, false);
        return attendanceDAO.insert(attendance);
    }

    public boolean recordOrUpdateAttendance(DailyAttendance attendance) throws SQLException {
        normalizeAndValidate(attendance, false);
        return attendanceDAO.upsertByWorkerAndDate(attendance);
    }

    public boolean updateAttendance(DailyAttendance attendance) throws SQLException {
        normalizeAndValidate(attendance, true);
        return attendanceDAO.update(attendance);
    }

    public boolean deleteAttendance(int id) throws SQLException {
        return attendanceDAO.delete(id);
    }

    public List<DailyAttendance> getAttendanceByDate(LocalDate date) throws SQLException {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        return attendanceDAO.getByDate(targetDate);
    }

    public List<DailyAttendance> getAttendanceByDateAndFactory(LocalDate date, int factoryId) throws SQLException {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        return attendanceDAO.getByDateAndFactory(targetDate, factoryId);
    }

    public List<DailyAttendance> getAttendanceByWorker(int workerId) throws SQLException {
        return attendanceDAO.getByWorkerId(workerId);
    }

    public List<DailyAttendance> getAbsentRecordsByDate(LocalDate date) throws SQLException {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        return attendanceDAO.getByDate(targetDate).stream()
                .filter(r -> "ABSENT".equalsIgnoreCase(r.getStatus()))
                .toList();
    }

    public int countPresentWorkersByDate(LocalDate date) throws SQLException {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        List<DailyAttendance> records = attendanceDAO.getByDate(targetDate);
        int count = 0;
        for (DailyAttendance record : records) {
            if ("PRESENT".equalsIgnoreCase(record.getStatus()) || "LATE".equalsIgnoreCase(record.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int countPresentWorkersByDate(String isoDate) throws SQLException {
        LocalDate parsed = (isoDate != null && !isoDate.isBlank()) ? LocalDate.parse(isoDate) : LocalDate.now();
        return countPresentWorkersByDate(parsed);
    }

    public int countAbsentWorkersByDate(LocalDate date) throws SQLException {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        int count = 0;
        for (DailyAttendance record : attendanceDAO.getByDate(targetDate)) {
            if ("ABSENT".equalsIgnoreCase(record.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int countLateWorkersByDate(LocalDate date) throws SQLException {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        int count = 0;
        for (DailyAttendance record : attendanceDAO.getByDate(targetDate)) {
            if ("LATE".equalsIgnoreCase(record.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public double calculateTotalOvertimeHours(LocalDate startDate, LocalDate endDate, Integer factoryId) throws SQLException {
        List<DailyAttendance> records = attendanceDAO.getByPeriod(startDate, endDate, factoryId);
        double totalOvertime = 0.0;
        for (DailyAttendance record : records) {
            if (!"ABSENT".equalsIgnoreCase(record.getStatus()) && !"LEAVE".equalsIgnoreCase(record.getStatus())) {
                totalOvertime += Math.max(0.0, record.getOvertimeHours());
            }
        }
        return totalOvertime;
    }
}