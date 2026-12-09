package com.msms.model;

import java.time.LocalDate;

public class DailyAttendance {

    private int id;
    private int workerId;
    private int factoryId;
    private int routeId;
    private LocalDate workDate;
    private double hoursWorked;
    private double overtimeHours;
    private String status;
    private String notes;

    public DailyAttendance() {
    }

    public DailyAttendance(int workerId, int factoryId, int routeId,
                           LocalDate workDate, double hoursWorked,
                           double overtimeHours, String status, String notes) {
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.routeId = routeId;
        this.workDate = workDate;
        this.hoursWorked = hoursWorked;
        this.overtimeHours = overtimeHours;
        this.status = status;
        this.notes = notes;
    }

    public DailyAttendance(int id, int workerId, int factoryId, int routeId,
                           LocalDate workDate, double hoursWorked,
                           double overtimeHours, String status, String notes) {
        this.id = id;
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.routeId = routeId;
        this.workDate = workDate;
        this.hoursWorked = hoursWorked;
        this.overtimeHours = overtimeHours;
        this.status = status;
        this.notes = notes;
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

    public int getRouteId() {
        return routeId;
    }

    public void setRouteId(int routeId) {
        this.routeId = routeId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public void setWorkDate(LocalDate workDate) {
        this.workDate = workDate;
    }

    public double getHoursWorked() {
        return hoursWorked;
    }

    public void setHoursWorked(double hoursWorked) {
        this.hoursWorked = hoursWorked;
    }

    public double getOvertimeHours() {
        return overtimeHours;
    }

    public void setOvertimeHours(double overtimeHours) {
        this.overtimeHours = overtimeHours;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
public String toString() {
    return "DailyAttendance{" +
            "id=" + id +
            ", workerId=" + workerId +
            ", factoryId=" + factoryId +
            ", routeId=" + routeId +
            ", workDate=" + workDate +
            ", hoursWorked=" + hoursWorked +
            ", overtimeHours=" + overtimeHours +
            ", status=" + status +
            ", notes=" + notes +
            "}";
}
}