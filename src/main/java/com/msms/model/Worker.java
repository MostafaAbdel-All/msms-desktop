package com.msms.model;

import java.time.LocalDate;

public class Worker {

    private int id;
    private String fullName;
    private String nationalId;
    private String phone;
    private String address;
    private String skillLevel;
    private double dailyWage;
    private String status;
    private LocalDate hireDate;

    public Worker() {
    }

    public Worker(String fullName, String nationalId, String phone,
                  String address, String skillLevel, double dailyWage,
                  String status, LocalDate hireDate) {
        this.fullName = fullName;
        this.nationalId = nationalId;
        this.phone = phone;
        this.address = address;
        this.skillLevel = skillLevel;
        this.dailyWage = dailyWage;
        this.status = status;
        this.hireDate = hireDate;
    }

    public Worker(int id, String fullName, String nationalId, String phone,
                  String address, String skillLevel, double dailyWage,
                  String status, LocalDate hireDate) {
        this.id = id;
        this.fullName = fullName;
        this.nationalId = nationalId;
        this.phone = phone;
        this.address = address;
        this.skillLevel = skillLevel;
        this.dailyWage = dailyWage;
        this.status = status;
        this.hireDate = hireDate;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getNationalId() {
        return nationalId;
    }

    public void setNationalId(String nationalId) {
        this.nationalId = nationalId;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getSkillLevel() {
        return skillLevel;
    }

    public void setSkillLevel(String skillLevel) {
        this.skillLevel = skillLevel;
    }

    public double getDailyWage() {
        return dailyWage;
    }

    public void setDailyWage(double dailyWage) {
        this.dailyWage = dailyWage;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    @Override
    public String toString() {
        return "Worker{" +
                "id=" + id +
                ", fullName='" + fullName + '\'' +
                ", nationalId='" + nationalId + '\'' +
                ", phone='" + phone + '\'' +
                ", address='" + address + '\'' +
                ", skillLevel='" + skillLevel + '\'' +
                ", dailyWage=" + dailyWage +
                ", status='" + status + '\'' +
                ", hireDate=" + hireDate +
                '}';
    }
}