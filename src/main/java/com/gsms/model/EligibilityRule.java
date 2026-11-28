package com.gsms.model;

import com.gsms.util.Fmt;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

public class EligibilityRule implements Serializable {

    private static final long serialVersionUID = 1L;

    private int ruleId;
    private int schemeId;
    private int minAge = 18;
    private int maxAge = 120;
    private Double maxIncome;           // null = no cap
    private double minIncome;
    private String allowedCategories = "ALL";
    private String locationType = "ALL";
    private String genderRestriction = "ALL";
    private double minLandAcres;

    /** "SC,ST" gives {SC, ST}; "ALL" gives an empty set, meaning everyone. */
    public Set<String> getCategorySet() {
        Set<String> set = new HashSet<>();
        if (allowedCategories == null || allowedCategories.equalsIgnoreCase("ALL")) {
            return set;
        }
        for (String c : allowedCategories.split(",")) {
            set.add(c.trim().toUpperCase());
        }
        return set;
    }

    /** One-line summary for tables and the details screen. */
    public String describe() {
        StringBuilder sb = new StringBuilder("Age " + minAge + "-" + maxAge);
        if (maxIncome != null) {
            sb.append(", income up to ").append(Fmt.money(maxIncome));
        }
        if (minIncome > 0) {
            sb.append(", income at least ").append(Fmt.money(minIncome));
        }
        if (!"ALL".equals(allowedCategories)) {
            sb.append(", categories ").append(allowedCategories);
        }
        if (!"ALL".equals(locationType)) {
            sb.append(", ").append(locationType.toLowerCase()).append(" only");
        }
        if (!"ALL".equals(genderRestriction)) {
            sb.append(", ").append("F".equals(genderRestriction) ? "women" : "men").append(" only");
        }
        if (minLandAcres > 0) {
            sb.append(", land at least ").append(minLandAcres).append(" acres");
        }
        return sb.toString();
    }

    public int getRuleId() { return ruleId; }
    public void setRuleId(int v) { this.ruleId = v; }
    public int getSchemeId() { return schemeId; }
    public void setSchemeId(int v) { this.schemeId = v; }
    public int getMinAge() { return minAge; }
    public void setMinAge(int v) { this.minAge = v; }
    public int getMaxAge() { return maxAge; }
    public void setMaxAge(int v) { this.maxAge = v; }
    public Double getMaxIncome() { return maxIncome; }
    public void setMaxIncome(Double v) { this.maxIncome = v; }
    public double getMinIncome() { return minIncome; }
    public void setMinIncome(double v) { this.minIncome = v; }
    public String getAllowedCategories() { return allowedCategories; }
    public void setAllowedCategories(String v) { this.allowedCategories = v; }
    public String getLocationType() { return locationType; }
    public void setLocationType(String v) { this.locationType = v; }
    public String getGenderRestriction() { return genderRestriction; }
    public void setGenderRestriction(String v) { this.genderRestriction = v; }
    public double getMinLandAcres() { return minLandAcres; }
    public void setMinLandAcres(double v) { this.minLandAcres = v; }
}
