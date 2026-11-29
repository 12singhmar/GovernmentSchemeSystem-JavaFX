package com.gsms.model;

import java.time.LocalDate;

/** A government scheme, together with its eligibility rule and fund pool. */
public class Scheme {

    private int id;
    private String name;
    private String code;
    private int departmentId;
    private String departmentName;
    private String category;          // short area name from the department, e.g. "Health"
    private String schemeType = "MAJOR";
    private String description;
    private LocalDate launchDate;
    private LocalDate endDate;          // null = open-ended
    private double baseBenefitAmount;
    private double maxBenefitAmount;
    private String applicableStates = "ALL";
    private boolean active = true;

    private EligibilityRule rule;
    private FundPool fundPool;

    /** Active, already launched and not past its end date. */
    public boolean isOpenOn(LocalDate day) {
        return active
                && (launchDate == null || !launchDate.isAfter(day))
                && (endDate == null || !endDate.isBefore(day));
    }

    public String getStatusText() {
        LocalDate today = LocalDate.now();
        if (!active) {
            return "Inactive";
        }
        if (launchDate != null && launchDate.isAfter(today)) {
            return "Not launched";
        }
        if (endDate != null && endDate.isBefore(today)) {
            return "Ended";
        }
        return "Open";
    }

    public int getId() { return id; }
    public void setId(int v) { this.id = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getCode() { return code; }
    public void setCode(String v) { this.code = v; }
    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int v) { this.departmentId = v; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String v) { this.departmentName = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }
    public String getSchemeType() { return schemeType; }
    public void setSchemeType(String v) { this.schemeType = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public LocalDate getLaunchDate() { return launchDate; }
    public void setLaunchDate(LocalDate v) { this.launchDate = v; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate v) { this.endDate = v; }
    public double getBaseBenefitAmount() { return baseBenefitAmount; }
    public void setBaseBenefitAmount(double v) { this.baseBenefitAmount = v; }
    public double getMaxBenefitAmount() { return maxBenefitAmount; }
    public void setMaxBenefitAmount(double v) { this.maxBenefitAmount = v; }
    public String getApplicableStates() { return applicableStates; }
    public void setApplicableStates(String v) { this.applicableStates = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
    public EligibilityRule getRule() { return rule; }
    public void setRule(EligibilityRule v) { this.rule = v; }
    public FundPool getFundPool() { return fundPool; }
    public void setFundPool(FundPool v) { this.fundPool = v; }

    @Override
    public String toString() {
        return name;
    }
}
