package com.msms.model;

public class Worker {
    private int id;
    private String fullName;    // full_name
    private String nationalId;  // national_id
    private String phone;
    private String jobTitle;    // job_title
    private double dailyWage;   // daily_wage

    public Worker() {}

    public Worker(int id, String fullName, String nationalId, String phone,
                  String jobTitle, double dailyWage) {
        this.id = id;
        this.fullName = fullName;
        this.nationalId = nationalId;
        this.phone = phone;
        this.jobTitle = jobTitle;
        this.dailyWage = dailyWage;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public double getDailyWage() { return dailyWage; }
    public void setDailyWage(double dailyWage) { this.dailyWage = dailyWage; }

    @Override
    public String toString() {
        return "Worker{id=" + id + ", fullName='" + fullName + "', nationalId='" + nationalId
                + "', phone='" + phone + "', jobTitle='" + jobTitle + "', dailyWage=" + dailyWage + "}";
    }
}
