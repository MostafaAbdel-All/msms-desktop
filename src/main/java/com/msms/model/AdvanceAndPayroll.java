package com.msms.model;

import java.time.LocalDate;

public class AdvanceAndPayroll {

    private int id;
    private int workerId;
    private String type;
    private double amount;
    private LocalDate transactionDate;
    private boolean isPaid;
    private String notes;

    public AdvanceAndPayroll() {
    }

    public AdvanceAndPayroll(int workerId, String type, double amount,
                             LocalDate transactionDate, boolean isPaid,
                             String notes) {
        this.workerId = workerId;
        this.type = type;
        this.amount = amount;
        this.transactionDate = transactionDate;
        this.isPaid = isPaid;
        this.notes = notes;
    }

    public AdvanceAndPayroll(int id, int workerId, String type,
                             double amount, LocalDate transactionDate,
                             boolean isPaid, String notes) {
        this.id = id;
        this.workerId = workerId;
        this.type = type;
        this.amount = amount;
        this.transactionDate = transactionDate;
        this.isPaid = isPaid;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public boolean isPaid() {
        return isPaid;
    }

    public void setPaid(boolean paid) {
        isPaid = paid;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        return "AdvanceAndPayroll{" +
                "id=" + id +
                ", workerId=" + workerId +
                ", type='" + type + '\'' +
                ", amount=" + amount +
                ", transactionDate=" + transactionDate +
                ", isPaid=" + isPaid +
                ", notes='" + notes + '\'' +
                '}';
    }
}