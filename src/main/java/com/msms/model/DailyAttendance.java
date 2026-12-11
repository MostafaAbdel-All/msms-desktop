package com.msms.model;

import java.time.LocalDate;

public class DailyAttendance {
    private int id;
    private int workerId;
    private int factoryId;
    private LocalDate attendanceDate;
    private String shiftName;
    private double overtimeHours;
    private String status; // PRESENT, ABSENT, LATE, LEAVE
    private boolean usedTransport;
    private int transportRouteId;
    private String notes;

    public DailyAttendance() {
        this.shiftName = "الوردية الأولى";
        this.usedTransport = true;
        this.transportRouteId = 0;
    }

    public DailyAttendance(int id, int workerId, int factoryId, LocalDate attendanceDate,
                           double overtimeHours, String status) {
        this.id = id;
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.attendanceDate = attendanceDate;
        this.shiftName = "الوردية الأولى";
        this.overtimeHours = overtimeHours;
        this.status = status;
        this.usedTransport = true;
        this.transportRouteId = 0;
    }

    public DailyAttendance(int id, int workerId, int factoryId, LocalDate attendanceDate,
                           String shiftName, double overtimeHours, String status) {
        this.id = id;
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.attendanceDate = attendanceDate;
        this.shiftName = (shiftName == null || shiftName.isBlank()) ? "الوردية الأولى" : shiftName.trim();
        this.overtimeHours = overtimeHours;
        this.status = status;
        this.usedTransport = true;
        this.transportRouteId = 0;
    }

    public DailyAttendance(int id, int workerId, int factoryId, LocalDate attendanceDate,
                           String shiftName, double overtimeHours, String status, boolean usedTransport) {
        this.id = id;
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.attendanceDate = attendanceDate;
        this.shiftName = (shiftName == null || shiftName.isBlank()) ? "الوردية الأولى" : shiftName.trim();
        this.overtimeHours = overtimeHours;
        this.status = status;
        this.usedTransport = usedTransport;
        this.transportRouteId = 0;
    }

    public DailyAttendance(int id, int workerId, int factoryId, LocalDate attendanceDate,
                           String shiftName, double overtimeHours, String status,
                           boolean usedTransport, int transportRouteId) {
        this.id = id;
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.attendanceDate = attendanceDate;
        this.shiftName = (shiftName == null || shiftName.isBlank()) ? "الوردية الأولى" : shiftName.trim();
        this.overtimeHours = overtimeHours;
        this.status = status;
        this.usedTransport = usedTransport;
        this.transportRouteId = Math.max(0, transportRouteId);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getWorkerId() {
        return workerId;
    }

    public void setWorkerId(int workerId) {
        this.workerId = workerId;
    }

    public int getFactoryId() {
        return factoryId;
    }

    public void setFactoryId(int factoryId) {
        this.factoryId = factoryId;
    }

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public String getShiftName() {
        return shiftName;
    }

    public void setShiftName(String shiftName) {
        this.shiftName = (shiftName == null || shiftName.isBlank()) ? "الوردية الأولى" : shiftName.trim();
    }

    public double getOvertimeHours() {
        return overtimeHours;
    }

    public void setOvertimeHours(double overtimeHours) {
        this.overtimeHours = overtimeHours;
    }

    public double getHoursWorked() {
        String st = status != null ? status.trim().toUpperCase() : "PRESENT";
        if ("ABSENT".equals(st) || "LEAVE".equals(st)) {
            return 0.0;
        }
        return 8.0 + Math.max(0.0, overtimeHours);
    }

    public void setHoursWorked(double hoursWorked) {
        this.overtimeHours = Math.max(0.0, hoursWorked - 8.0);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isUsedTransport() {
        return usedTransport;
    }

    public void setUsedTransport(boolean usedTransport) {
        this.usedTransport = usedTransport;
    }

    public int getTransportRouteId() {
        return transportRouteId;
    }

    public void setTransportRouteId(int transportRouteId) {
        this.transportRouteId = Math.max(0, transportRouteId);
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}