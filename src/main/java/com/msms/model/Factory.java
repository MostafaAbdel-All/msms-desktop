package com.msms.model;

public class Factory {

    private int id;
    private String name;
    private String industryType;
    private String contactPerson;
    private String phone;
    private String address;
    private double agreedDailyRate;
    private boolean isActive;

    public Factory() {
    }

    public Factory(String name, String industryType, String contactPerson,
                   String phone, String address, double agreedDailyRate,
                   boolean isActive) {
        this.name = name;
        this.industryType = industryType;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.address = address;
        this.agreedDailyRate = agreedDailyRate;
        this.isActive = isActive;
    }

    public Factory(int id, String name, String industryType,
                   String contactPerson, String phone, String address,
                   double agreedDailyRate, boolean isActive) {
        this.id = id;
        this.name = name;
        this.industryType = industryType;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.address = address;
        this.agreedDailyRate = agreedDailyRate;
        this.isActive = isActive;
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

    public String getIndustryType() {
        return industryType;
    }

    public void setIndustryType(String industryType) {
        this.industryType = industryType;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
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

    public double getAgreedDailyRate() {
        return agreedDailyRate;
    }

    public void setAgreedDailyRate(double agreedDailyRate) {
        this.agreedDailyRate = agreedDailyRate;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    @Override
    public String toString() {
        return "Factory{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", industryType='" + industryType + '\'' +
                ", contactPerson='" + contactPerson + '\'' +
                ", phone='" + phone + '\'' +
                ", address='" + address + '\'' +
                ", agreedDailyRate=" + agreedDailyRate +
                ", isActive=" + isActive +
                '}';
    }
}