package com.gsms.model;

import java.io.Serializable;
import java.time.LocalDate;

public class FundPool implements Serializable {

    private static final long serialVersionUID = 1L;

    private int poolId;
    private int schemeId;
    private String financialYear;
    private double totalBudget;
    private double disbursedAmount;
    private LocalDate lastUpdated;

    /** Rounded to paise so floating-point noise never shows up on screen. */
    public double getRemaining() {
        return Math.round((totalBudget - disbursedAmount) * 100.0) / 100.0;
    }

    public double getUtilisationPercent() {
        return totalBudget == 0 ? 0 : Math.round(disbursedAmount * 10000.0 / totalBudget) / 100.0;
    }

    public String getBudgetStatus() {
        double used = totalBudget == 0 ? 0 : disbursedAmount / totalBudget;
        return used >= 0.9 ? "CRITICAL" : used >= 0.5 ? "MODERATE" : "HEALTHY";
    }

    public boolean canPay(double amount) {
        return getRemaining() >= amount;
    }

    public int getPoolId() { return poolId; }
    public void setPoolId(int v) { this.poolId = v; }
    public int getSchemeId() { return schemeId; }
    public void setSchemeId(int v) { this.schemeId = v; }
    public String getFinancialYear() { return financialYear; }
    public void setFinancialYear(String v) { this.financialYear = v; }
    public double getTotalBudget() { return totalBudget; }
    public void setTotalBudget(double v) { this.totalBudget = v; }
    public double getDisbursedAmount() { return disbursedAmount; }
    public void setDisbursedAmount(double v) { this.disbursedAmount = v; }
    public LocalDate getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDate v) { this.lastUpdated = v; }
}
