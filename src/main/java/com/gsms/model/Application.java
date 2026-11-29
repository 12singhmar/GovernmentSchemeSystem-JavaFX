package com.gsms.model;

import java.time.LocalDate;

/**
 * A citizen's application to a scheme. The officer's decision is stored here too
 * (officerId, decisionDate, rejectionReason, remarks), as in the Oracle design.
 * UI code that also uses javafx.application.Application refers to this class by full name.
 */
public class Application {

    private int id;
    private int citizenId;
    private String citizenName;
    private int schemeId;
    private String schemeName;
    private int schemeDepartmentId;
    private Integer officerId;
    private String officerName;
    private LocalDate applyDate;
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;
    private double priorityScore;
    private Double benefitAmount;
    private LocalDate decisionDate;
    private String rejectionReason;
    private String remarks;

    /** Reference shown to users instead of the database id, e.g. GSMS/2026/000149. */
    public static String referenceFor(int year, int id) {
        return String.format("GSMS/%d/%06d", year, id);
    }

    public String getReferenceNo() {
        return referenceFor(applyDate == null ? java.time.LocalDate.now().getYear() : applyDate.getYear(), id);
    }

    public int getId() { return id; }
    public void setId(int v) { this.id = v; }
    public int getCitizenId() { return citizenId; }
    public void setCitizenId(int v) { this.citizenId = v; }
    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String v) { this.citizenName = v; }
    public int getSchemeId() { return schemeId; }
    public void setSchemeId(int v) { this.schemeId = v; }
    public String getSchemeName() { return schemeName; }
    public void setSchemeName(String v) { this.schemeName = v; }
    public int getSchemeDepartmentId() { return schemeDepartmentId; }
    public void setSchemeDepartmentId(int v) { this.schemeDepartmentId = v; }
    public Integer getOfficerId() { return officerId; }
    public void setOfficerId(Integer v) { this.officerId = v; }
    public String getOfficerName() { return officerName; }
    public void setOfficerName(String v) { this.officerName = v; }
    public LocalDate getApplyDate() { return applyDate; }
    public void setApplyDate(LocalDate v) { this.applyDate = v; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus v) { this.status = v; }
    public double getPriorityScore() { return priorityScore; }
    public void setPriorityScore(double v) { this.priorityScore = v; }
    public Double getBenefitAmount() { return benefitAmount; }
    public void setBenefitAmount(Double v) { this.benefitAmount = v; }
    public LocalDate getDecisionDate() { return decisionDate; }
    public void setDecisionDate(LocalDate v) { this.decisionDate = v; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String v) { this.rejectionReason = v; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String v) { this.remarks = v; }
}
