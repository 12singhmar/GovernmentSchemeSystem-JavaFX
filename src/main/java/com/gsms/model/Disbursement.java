package com.gsms.model;

import java.time.LocalDate;

public class Disbursement {

    private int id;
    private int applicationId;
    private String schemeName;
    private String citizenName;
    private double amount;
    private LocalDate disbursementDate;
    private String paymentMode = "DBT";
    private String transactionRef;
    private String bankAccount;
    private String status = "PROCESSED";
    private Integer disbursedBy;

    public int getId() { return id; }
    public void setId(int v) { this.id = v; }
    public int getApplicationId() { return applicationId; }
    public void setApplicationId(int v) { this.applicationId = v; }
    public String getSchemeName() { return schemeName; }
    public void setSchemeName(String v) { this.schemeName = v; }
    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String v) { this.citizenName = v; }
    public double getAmount() { return amount; }
    public void setAmount(double v) { this.amount = v; }
    public LocalDate getDisbursementDate() { return disbursementDate; }
    public void setDisbursementDate(LocalDate v) { this.disbursementDate = v; }
    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String v) { this.paymentMode = v; }
    public String getTransactionRef() { return transactionRef; }
    public void setTransactionRef(String v) { this.transactionRef = v; }
    public String getBankAccount() { return bankAccount; }
    public void setBankAccount(String v) { this.bankAccount = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public Integer getDisbursedBy() { return disbursedBy; }
    public void setDisbursedBy(Integer v) { this.disbursedBy = v; }
}
