package com.gsms.model;

import java.time.LocalDate;

public class CitizenDocument {

    public static final String[] TYPES = {
        "AADHAAR", "INCOME_CERT", "CASTE_CERT", "LAND_RECORD", "BANK_PASSBOOK", "RATION_CARD"};

    private int id;
    private int citizenId;
    private String docType;
    private String docNumber;
    private LocalDate uploadDate;
    private String status = "PENDING";
    private Integer verifiedBy;

    /** "INCOME_CERT" -> "Income certificate", for display. */
    public static String typeLabel(String type) {
        switch (type) {
            case "AADHAAR": return "Aadhaar card";
            case "INCOME_CERT": return "Income certificate";
            case "CASTE_CERT": return "Caste certificate";
            case "LAND_RECORD": return "Land record";
            case "BANK_PASSBOOK": return "Bank passbook";
            case "RATION_CARD": return "Ration card";
            default: return type;
        }
    }

    public String getTypeLabel() {
        return typeLabel(docType);
    }

    public String getStatusLabel() {
        return status == null ? "" : status.charAt(0) + status.substring(1).toLowerCase();
    }

    public int getId() { return id; }
    public void setId(int v) { this.id = v; }
    public int getCitizenId() { return citizenId; }
    public void setCitizenId(int v) { this.citizenId = v; }
    public String getDocType() { return docType; }
    public void setDocType(String v) { this.docType = v; }
    public String getDocNumber() { return docNumber; }
    public void setDocNumber(String v) { this.docNumber = v; }
    public LocalDate getUploadDate() { return uploadDate; }
    public void setUploadDate(LocalDate v) { this.uploadDate = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public Integer getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Integer v) { this.verifiedBy = v; }
}
