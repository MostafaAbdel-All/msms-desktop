package com.msms.service;

import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.TransportRoute;
import java.util.List;

public class BillingService {

    public double calculateFactoryWorkBilling(Factory factory, List<DailyAttendance> attendanceRecords) {
        if (factory == null || attendanceRecords == null || attendanceRecords.isEmpty()) {
            return 0.0;
        }
        long activeDaysCount = attendanceRecords.stream()
                .filter(att -> att != null && att.getFactoryId() == factory.getId())
                .map(DailyAttendance::getWorkDate)
                .distinct()
                .count();

        return activeDaysCount * factory.getAgreedDailyRate();
    }

    public double calculateTransportBilling(List<TransportRoute> routes, int activeDays) {
        if (routes == null || routes.isEmpty() || activeDays <= 0) {
            return 0.0;
        }
        double dailyRoutesTotal = 0.0;
        for (TransportRoute route : routes) {
            if (route != null) {
                dailyRoutesTotal += route.getDailyCost();
            }
        }
        return dailyRoutesTotal * activeDays;
    }

    public double calculateTotalInvoice(
            Factory factory,
            List<DailyAttendance> attendanceRecords,
            List<TransportRoute> routes,
            int activeDays
    ) {
        return calculateFactoryWorkBilling(factory, attendanceRecords)
                + calculateTransportBilling(routes, activeDays);
    }
}