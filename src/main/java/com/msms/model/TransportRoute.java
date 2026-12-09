package com.msms.model;

public class TransportRoute {

    private int id;
    private String routeName;
    private String vehicleType;
    private String driverName;
    private String driverPhone;
    private double dailyCost;
    private int factoryId;

    public TransportRoute() {
    }

    public TransportRoute(String routeName, String vehicleType,
                          String driverName, String driverPhone,
                          double dailyCost, int factoryId) {
        this.routeName = routeName;
        this.vehicleType = vehicleType;
        this.driverName = driverName;
        this.driverPhone = driverPhone;
        this.dailyCost = dailyCost;
        this.factoryId = factoryId;
    }

    public TransportRoute(int id, String routeName, String vehicleType,
                          String driverName, String driverPhone,
                          double dailyCost, int factoryId) {
        this.id = id;
        this.routeName = routeName;
        this.vehicleType = vehicleType;
        this.driverName = driverName;
        this.driverPhone = driverPhone;
        this.dailyCost = dailyCost;
        this.factoryId = factoryId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getRouteName() {
        return routeName;
    }

    public void setRouteName(String routeName) {
        this.routeName = routeName;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public String getDriverPhone() {
        return driverPhone;
    }

    public void setDriverPhone(String driverPhone) {
        this.driverPhone = driverPhone;
    }

    public double getDailyCost() {
        return dailyCost;
    }

    public void setDailyCost(double dailyCost) {
        this.dailyCost = dailyCost;
    }

    public int getFactoryId() {
        return factoryId;
    }

    public void setFactoryId(int factoryId) {
        this.factoryId = factoryId;
    }

    @Override
    public String toString() {
        return "TransportRoute{" +
                "id=" + id +
                ", routeName='" + routeName + '\'' +
                ", vehicleType='" + vehicleType + '\'' +
                ", driverName='" + driverName + '\'' +
                ", driverPhone='" + driverPhone + '\'' +
                ", dailyCost=" + dailyCost +
                ", factoryId=" + factoryId +
                '}';
    }
}