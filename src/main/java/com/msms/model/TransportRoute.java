package com.msms.model;

public class TransportRoute {
    private int id;
    private String routeName;          // route_name
    private String driverName;         // driver_name
    private String phone;
    private double vehicleCostPerTrip; // vehicle_cost_per_trip

    public TransportRoute() {}

    public TransportRoute(int id, String routeName, String driverName, String phone,
                          double vehicleCostPerTrip) {
        this.id = id;
        this.routeName = routeName;
        this.driverName = driverName;
        this.phone = phone;
        this.vehicleCostPerTrip = vehicleCostPerTrip;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public double getVehicleCostPerTrip() { return vehicleCostPerTrip; }
    public void setVehicleCostPerTrip(double vehicleCostPerTrip) { this.vehicleCostPerTrip = vehicleCostPerTrip; }

    @Override
    public String toString() {
        return "TransportRoute{id=" + id + ", routeName='" + routeName + "', driverName='" + driverName
                + "', phone='" + phone + "', vehicleCostPerTrip=" + vehicleCostPerTrip + "}";
    }
}
