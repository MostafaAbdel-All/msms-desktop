package com.msms.model;

public class Factory {
    private int id;
    private String name;
    private String location;
    private String contactPhone;
    private double dailyBillingRate;
    private boolean active;

    public Factory() {
        this.active = true;
    }

    public Factory(int id, String name, String location, String contactPhone, double dailyBillingRate, boolean active) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.contactPhone = contactPhone;
        this.dailyBillingRate = dailyBillingRate;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public double getDailyBillingRate() {
        return dailyBillingRate;
    }

    public void setDailyBillingRate(double dailyBillingRate) {
        this.dailyBillingRate = dailyBillingRate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name != null ? name : ("Factory #" + id);
    }
}