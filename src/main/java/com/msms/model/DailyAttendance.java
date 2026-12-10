package com.msms.model;

public class DailyAttendance {
    private int id;
    private int workerId;      // FK -> workers.id
    private int factoryId;     // FK -> factories.id
    private String workDate;   // work_date (yyyy-MM-dd)
    private double hoursWorked; // hours_worked
    private String status;     // PRESENT / ABSENT / LATE / ...

    public DailyAttendance() {}

    public DailyAttendance(int id, int workerId, int factoryId, String workDate,
                           double hoursWorked, String status) {
        this.id = id;
        this.workerId = workerId;
        this.factoryId = factoryId;
        this.workDate = workDate;
        this.hoursWorked = hoursWorked;
        this.status = status;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getWorkerId() { return workerId; }
    public void setWorkerId(int workerId) { this.workerId = workerId; }
    public int getFactoryId() { return factoryId; }
    public void setFactoryId(int factoryId) { this.factoryId = factoryId; }
    public String getWorkDate() { return workDate; }
    public void setWorkDate(String workDate) { this.workDate = workDate; }
    public double getHoursWorked() { return hoursWorked; }
    public void setHoursWorked(double hoursWorked) { this.hoursWorked = hoursWorked; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return "DailyAttendance{id=" + id + ", workerId=" + workerId + ", factoryId=" + factoryId
                + ", workDate='" + workDate + "', hoursWorked=" + hoursWorked + ", status='" + status + "'}";
    }
}
