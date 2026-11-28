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
