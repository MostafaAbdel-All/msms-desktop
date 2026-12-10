package com.msms.service;

import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.TransportRoute;
import com.msms.model.Worker;
import java.util.List;
import java.util.Map;

/** Task 2.4 - factory invoices and net profitability after transport costs. */
public class BillingService {

    private final AttendanceService attendanceService = new AttendanceService();
    private final PayrollService payrollService = new PayrollService();

    /** Factory invoice = worker-days attended at the factory x supply_rate. */
    public double generateFactoryInvoice(Factory factory, List<DailyAttendance> records) {
        if (factory == null) throw new IllegalArgumentException("Factory is required");
        int workerDays = 0;
        if (records != null) {
            for (DailyAttendance a : records) {
                if (a.getFactoryId() == factory.getId() && attendanceService.isPresent(a)
                        && a.getHoursWorked() > 0) workerDays++;
            }
        }
        return PayrollService.round(workerDays * factory.getSupplyRate());
    }

    /** Total wages paid to workers who worked at the factory. */
    public double totalWorkerCost(Factory factory, List<DailyAttendance> records,
                                  Map<Integer, Worker> workersById) {
        if (factory == null) throw new IllegalArgumentException("Factory is required");
        double total = 0;
        if (records == null || workersById == null) return 0;
        for (DailyAttendance a : records) {
            if (a.getFactoryId() != factory.getId()) continue;
            Worker w = workersById.get(a.getWorkerId());
            if (w != null) total += payrollService.calculateGrossPay(w, List.of(a));
        }
        return PayrollService.round(total);
    }

    /** Transport cost = number of trips x vehicle_cost_per_trip (no route = 0). */
    public double transportCost(TransportRoute route, int numberOfTrips) {
        if (numberOfTrips < 0) throw new IllegalArgumentException("Trips cannot be negative");
        if (route == null) return 0;
        return PayrollService.round(numberOfTrips * route.getVehicleCostPerTrip());
    }

    /** Net profit = invoice - worker wages - transport. */
    public double calculateNetProfit(double invoice, double workersCost, double transportCost) {
        return PayrollService.round(invoice - workersCost - transportCost);
    }

    public double calculateNetProfit(Factory factory, List<DailyAttendance> records,
                                     Map<Integer, Worker> workersById,
                                     TransportRoute route, int numberOfTrips) {
        double invoice = generateFactoryInvoice(factory, records);
        double workers = totalWorkerCost(factory, records, workersById);
        double transport = transportCost(route, numberOfTrips);
        return calculateNetProfit(invoice, workers, transport);
    }
}
