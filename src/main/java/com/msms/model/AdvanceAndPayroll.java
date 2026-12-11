package com.msms.model;

import java.time.LocalDate;

public class AdvanceAndPayroll {
    private int id;
    private int workerId;
    private String entryType; // ADVANCE, BONUS, DEDUCTION, PAYROLL
    private double amount;
    private LocalDate entryDate;
    private String periodLabel; // مثلاً 2026-12
    private String notes;
    private boolean settled;
    private LocalDate settledDate;

    public AdvanceAndPayroll() {
        this.entryDate = LocalDate.now();
    }

    public AdvanceAndPayroll(int id, int workerId, String entryType, double amount,
                             LocalDate entryDate, String periodLabel, String notes) {
        this.id = id;
        this.workerId = workerId;
        this.entryType = entryType;
        this.amount = amount;
        this.entryDate = entryDate;
        this.periodLabel = periodLabel;
        this.notes = notes;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getWorkerId() {
        return workerId;
    }

    public void setWorkerId(int workerId) {
        this.workerId = workerId;
    }

    public String getEntryType() {
        return entryType;
    }

    public void setEntryType(String entryType) {
        this.entryType = entryType;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public LocalDate getEntryDate() {
        return entryDate;
    }

    public void setEntryDate(LocalDate entryDate) {
        this.entryDate = entryDate;
    }

    public String getPeriodLabel() {
        return periodLabel;
    }

    public void setPeriodLabel(String periodLabel) {
        this.periodLabel = periodLabel;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isSettled() {
        return settled;
    }

    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    public LocalDate getSettledDate() {
        return settledDate;
    }

    public void setSettledDate(LocalDate settledDate) {
        this.settledDate = settledDate;
    }
}