package com.msms.model;

public class Worker {
    private int id;
    private String fullName;
    private String nationalId;
    private String phone;
    private String roleOrSpecialty;
    private double dailyWage;
    private int factoryId;
    private int transportRouteId;
    private boolean active;

    public Worker() {
        this.active = true;
    }

    public Worker(int id, String fullName, String nationalId, String phone, String roleOrSpecialty,
                  double dailyWage, int factoryId, int transportRouteId, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.nationalId = nationalId;
        this.phone = phone;
        this.roleOrSpecialty = roleOrSpecialty;
        this.dailyWage = dailyWage;
        this.factoryId = factoryId;
        this.transportRouteId = transportRouteId;
        this.active = active;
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

    public String getRoleOrSpecialty() {
        return roleOrSpecialty;
    }

    public void setRoleOrSpecialty(String roleOrSpecialty) {
        this.roleOrSpecialty = roleOrSpecialty;
    }

    public double getDailyWage() {
        return dailyWage;
    }

    public void setDailyWage(double dailyWage) {
        this.dailyWage = dailyWage;
    }

    public int getFactoryId() {
        return factoryId;
    }

    public void setFactoryId(int factoryId) {
        this.factoryId = factoryId;
    }

    public int getTransportRouteId() {
        return transportRouteId;
    }

    public void setTransportRouteId(int transportRouteId) {
        this.transportRouteId = transportRouteId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return fullName != null ? fullName : ("Worker #" + id);
    }
}