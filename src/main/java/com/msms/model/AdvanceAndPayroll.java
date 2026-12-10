package com.msms.model;

public class AdvanceAndPayroll {
    private int id;
    private int workerId;          // FK -> workers.id
    private double advanceAmount;  // advance_amount
    private String deductionDate;  // deduction_date (yyyy-MM-dd)
    private double netSalary;      // net_salary

    public AdvanceAndPayroll() {}

    public AdvanceAndPayroll(int id, int workerId, double advanceAmount,
                             String deductionDate, double netSalary) {
        this.id = id;
        this.workerId = workerId;
        this.advanceAmount = advanceAmount;
        this.deductionDate = deductionDate;
        this.netSalary = netSalary;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getWorkerId() { return workerId; }
    public void setWorkerId(int workerId) { this.workerId = workerId; }
    public double getAdvanceAmount() { return advanceAmount; }
    public void setAdvanceAmount(double advanceAmount) { this.advanceAmount = advanceAmount; }
    public String getDeductionDate() { return deductionDate; }
    public void setDeductionDate(String deductionDate) { this.deductionDate = deductionDate; }
    public double getNetSalary() { return netSalary; }
    public void setNetSalary(double netSalary) { this.netSalary = netSalary; }

    @Override
    public String toString() {
        return "AdvanceAndPayroll{id=" + id + ", workerId=" + workerId + ", advanceAmount=" + advanceAmount
                + ", deductionDate='" + deductionDate + "', netSalary=" + netSalary + "}";
    }
}
