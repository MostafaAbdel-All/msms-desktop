package com.msms.service;

import com.msms.dao.DailyAttendanceDAO;
import com.msms.dao.FactoryDAO;
import com.msms.dao.TransportRouteDAO;
import com.msms.dao.WorkerDAO;
import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.TransportRoute;
import com.msms.model.Worker;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BillingService {

    private static final double STANDARD_SHIFT_HOURS = 8.0;
    private static final double OVERTIME_MULTIPLIER = 1.0;

    private final FactoryDAO factoryDAO;
    private final WorkerDAO workerDAO;
    private final DailyAttendanceDAO attendanceDAO;
    private final TransportRouteDAO routeDAO;

    public BillingService() {
        this.factoryDAO = new FactoryDAO();
        this.workerDAO = new WorkerDAO();
        this.attendanceDAO = new DailyAttendanceDAO();
        this.routeDAO = new TransportRouteDAO();
    }

    public double calculateFactoryBilling(int factoryId, LocalDate startDate, LocalDate endDate) throws SQLException {
        FactoryInvoiceSummary summary = generateFactoryInvoiceSummary(factoryId, startDate, endDate);
        return summary.getTotalBilling();
    }

    public FactoryInvoiceSummary generateFactoryInvoiceSummary(int factoryId, LocalDate startDate, LocalDate endDate) throws SQLException {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Invalid billing date range.");
        }

        Factory factory = factoryDAO.getById(factoryId);
        if (factory == null) {
            throw new IllegalArgumentException("Factory not found with ID: " + factoryId);
        }

        double ratePerManDay = factory.getDailyBillingRate();
        List<Worker> workers = workerDAO.getAll();
        Map<Integer, String> workerNameById = new LinkedHashMap<>();
        for (Worker w : workers) {
            String name = (w.getFullName() != null && !w.getFullName().isBlank())
                    ? w.getFullName().trim()
                    : ("عامل #" + w.getId());
            workerNameById.put(w.getId(), name);
        }

        Map<Integer, List<LocalDate>> datesPerWorker = new LinkedHashMap<>();
        Map<Integer, Double> overtimePerWorker = new LinkedHashMap<>();
        double totalOvertimeHours = 0.0;
        int billableManDays = 0;

        List<DailyAttendance> allAttendance = attendanceDAO.getAll();
        for (DailyAttendance att : allAttendance) {
            if (att.getFactoryId() != factoryId) {
                continue;
            }
            LocalDate d = att.getAttendanceDate();
            if (d == null || d.isBefore(startDate) || d.isAfter(endDate)) {
                continue;
            }
            String status = att.getStatus() != null ? att.getStatus().toUpperCase() : "";
            if ("PRESENT".equals(status) || "LATE".equals(status)) {
                double ot = Math.max(0.0, att.getOvertimeHours());
                billableManDays++;
                totalOvertimeHours += ot;
                datesPerWorker.computeIfAbsent(att.getWorkerId(), k -> new ArrayList<>()).add(d);
                overtimePerWorker.merge(att.getWorkerId(), ot, Double::sum);
            }
        }

        double hourlyRate = ratePerManDay / STANDARD_SHIFT_HOURS;
        List<WorkerShiftDetail> workerDetails = new ArrayList<>();
        List<String> workerNames = new ArrayList<>();

        for (Map.Entry<Integer, List<LocalDate>> entry : datesPerWorker.entrySet()) {
            int wId = entry.getKey();
            List<LocalDate> dates = new ArrayList<>(entry.getValue());
            dates.sort(LocalDate::compareTo);
            double workerOt = overtimePerWorker.getOrDefault(wId, 0.0);
            String wName = workerNameById.getOrDefault(wId, "عامل #" + wId);
            workerNames.add(wName);
            workerDetails.add(new WorkerShiftDetail(wId, wName, dates.size(), workerOt, dates));
        }

        double shiftsAmount = billableManDays * ratePerManDay;
        double overtimeAmount = totalOvertimeHours * hourlyRate * OVERTIME_MULTIPLIER;
        double totalBilling = shiftsAmount + overtimeAmount;

        String factoryName = (factory.getName() != null && !factory.getName().isBlank())
                ? factory.getName().trim()
                : ("مصنع #" + factory.getId());

        return new FactoryInvoiceSummary(
                factory.getId(),
                factoryName,
                startDate,
                endDate,
                ratePerManDay,
                workerDetails.size(),
                billableManDays,
                totalOvertimeHours,
                overtimeAmount,
                totalBilling,
                workerNames,
                workerDetails
        );
    }

    public double calculateTransportCost(LocalDate startDate, LocalDate endDate) throws SQLException {
        List<DailyAttendance> allAttendance = attendanceDAO.getAll();
        List<Worker> workers = workerDAO.getAll();
        List<TransportRoute> routes = routeDAO.getAll();

        double totalCost = 0.0;
        Set<String> countedDayRouteKeys = new HashSet<>();

        for (DailyAttendance att : allAttendance) {
            LocalDate d = att.getAttendanceDate();
            if (d == null || d.isBefore(startDate) || d.isAfter(endDate)) {
                continue;
            }
            String status = att.getStatus() != null ? att.getStatus().toUpperCase() : "";
            if (!"PRESENT".equals(status) && !"LATE".equals(status)) {
                continue;
            }

            Worker worker = findWorkerById(workers, att.getWorkerId());
            if (worker == null || worker.getTransportRouteId() <= 0) {
                continue;
            }

            String key = d.toString() + ":" + worker.getTransportRouteId();
            if (countedDayRouteKeys.add(key)) {
                TransportRoute route = findRouteById(routes, worker.getTransportRouteId());
                if (route != null) {
                    totalCost += route.getDailyCost();
                }
            }
        }

        return totalCost;
    }

    private Worker findWorkerById(List<Worker> workers, int id) {
        for (Worker w : workers) {
            if (w.getId() == id) {
                return w;
            }
        }
        return null;
    }

    private TransportRoute findRouteById(List<TransportRoute> routes, int id) {
        for (TransportRoute r : routes) {
            if (r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    public static class WorkerShiftDetail {
        private final int workerId;
        private final String workerName;
        private final int shiftsCount;
        private final double overtimeHours;
        private final List<LocalDate> attendanceDates;

        public WorkerShiftDetail(int workerId, String workerName, int shiftsCount) {
            this(workerId, workerName, shiftsCount, 0.0, List.of());
        }

        public WorkerShiftDetail(int workerId, String workerName, int shiftsCount, List<LocalDate> attendanceDates) {
            this(workerId, workerName, shiftsCount, 0.0, attendanceDates);
        }

        public WorkerShiftDetail(int workerId,
                                 String workerName,
                                 int shiftsCount,
                                 double overtimeHours,
                                 List<LocalDate> attendanceDates) {
            this.workerId = workerId;
            this.workerName = workerName;
            this.shiftsCount = shiftsCount;
            this.overtimeHours = overtimeHours;
            this.attendanceDates = attendanceDates != null ? attendanceDates : List.of();
        }

        public int getWorkerId() {
            return workerId;
        }

        public String getWorkerName() {
            return workerName;
        }

        public int getShiftsCount() {
            return shiftsCount;
        }

        public double getOvertimeHours() {
            return overtimeHours;
        }

        public List<LocalDate> getAttendanceDates() {
            return attendanceDates;
        }
    }

    public static class FactoryInvoiceSummary {
        private final int factoryId;
        private final String factoryName;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final double dailyRate;
        private final int workersCount;
        private final int totalShiftsOrDays;
        private final double totalOvertimeHours;
        private final double overtimeAmount;
        private final double totalBilling;
        private final List<String> workerNames;
        private final List<WorkerShiftDetail> workerDetails;

        public FactoryInvoiceSummary(int factoryId,
                                     String factoryName,
                                     LocalDate startDate,
                                     LocalDate endDate,
                                     double dailyRate,
                                     int workersCount,
                                     int totalShiftsOrDays,
                                     double totalOvertimeHours,
                                     double overtimeAmount,
                                     double totalBilling,
                                     List<String> workerNames,
                                     List<WorkerShiftDetail> workerDetails) {
            this.factoryId = factoryId;
            this.factoryName = factoryName;
            this.startDate = startDate;
            this.endDate = endDate;
            this.dailyRate = dailyRate;
            this.workersCount = workersCount;
            this.totalShiftsOrDays = totalShiftsOrDays;
            this.totalOvertimeHours = totalOvertimeHours;
            this.overtimeAmount = overtimeAmount;
            this.totalBilling = totalBilling;
            this.workerNames = workerNames;
            this.workerDetails = workerDetails;
        }

        public int getFactoryId() {
            return factoryId;
        }

        public String getFactoryName() {
            return factoryName;
        }

        public LocalDate getStartDate() {
            return startDate;
        }

        public LocalDate getEndDate() {
            return endDate;
        }

        public double getDailyRate() {
            return dailyRate;
        }

        public int getWorkersCount() {
            return workersCount;
        }

        public int getTotalShiftsOrDays() {
            return totalShiftsOrDays;
        }

        public double getTotalOvertimeHours() {
            return totalOvertimeHours;
        }

        public double getOvertimeAmount() {
            return overtimeAmount;
        }

        public double getTotalBilling() {
            return totalBilling;
        }

        public List<String> getWorkerNames() {
            return workerNames;
        }

        public List<WorkerShiftDetail> getWorkerDetails() {
            return workerDetails;
        }
    }
}