package com.msms.model;

public class TransportRoute {
    private int id;
    private String routeName;
    private String pickupPoint;
    private String driverName;
    private String vehiclePlate;
    private double dailyCost;
    private int passengerCount;
    private boolean active;

    public TransportRoute() {
        this.active = true;
        this.passengerCount = 1;
    }

    public TransportRoute(int id, String routeName, String pickupPoint, String driverName,
                          String vehiclePlate, double dailyCost, boolean active) {
        this(id, routeName, pickupPoint, driverName, vehiclePlate, dailyCost, 1, active);
    }

    public TransportRoute(int id, String routeName, String pickupPoint, String driverName,
                          String vehiclePlate, double dailyCost, int passengerCount, boolean active) {
        this.id = id;
        this.routeName = routeName;
        this.pickupPoint = pickupPoint;
        this.driverName = driverName;
        this.vehiclePlate = vehiclePlate;
        this.dailyCost = dailyCost;
        this.passengerCount = Math.max(0, passengerCount);
        this.active = active;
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

    public String getPickupPoint() {
        return pickupPoint;
    }

    public void setPickupPoint(String pickupPoint) {
        this.pickupPoint = pickupPoint;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public String getVehiclePlate() {
        return vehiclePlate;
    }

    public void setVehiclePlate(String vehiclePlate) {
        this.vehiclePlate = vehiclePlate;
    }

    public double getDailyCost() {
        return dailyCost;
    }

    public void setDailyCost(double dailyCost) {
        this.dailyCost = dailyCost;
    }

    public int getPassengerCount() {
        return passengerCount;
    }

    public void setPassengerCount(int passengerCount) {
        this.passengerCount = Math.max(0, passengerCount);
    }

    public double getCostPerPassenger() {
        if (passengerCount <= 0 || dailyCost <= 0.0) {
            return 0.0;
        }
        return dailyCost / passengerCount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return routeName != null ? routeName : ("Route #" + id);
    }
}