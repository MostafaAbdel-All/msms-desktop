package com.msms.model;

public class Factory {
    private int id;
    private String factoryName;     // factory_name
    private String contactPerson;   // contact_person
    private String phone;
    private String location;
    private double supplyRate;      // supply_rate (سعر توريد العامل في اليوم)

    public Factory() {}

    public Factory(int id, String factoryName, String contactPerson, String phone,
                   String location, double supplyRate) {
        this.id = id;
        this.factoryName = factoryName;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.location = location;
        this.supplyRate = supplyRate;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getFactoryName() { return factoryName; }
    public void setFactoryName(String factoryName) { this.factoryName = factoryName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public double getSupplyRate() { return supplyRate; }
    public void setSupplyRate(double supplyRate) { this.supplyRate = supplyRate; }

    @Override
    public String toString() {
        return "Factory{id=" + id + ", factoryName='" + factoryName + "', contactPerson='" + contactPerson
                + "', phone='" + phone + "', location='" + location + "', supplyRate=" + supplyRate + "}";
    }
}
