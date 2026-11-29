package com.gsms.model;

public class AuditEntry {

    private int id;
    private int applicationId;
    private String oldStatus;
    private String newStatus;
    private String changedBy;
    private String changeDate;   // 'yyyy-MM-dd HH:mm:ss'
    private String note;

    public AuditEntry() {
    }

    public AuditEntry(int applicationId, ApplicationStatus oldStatus, ApplicationStatus newStatus,
                      String changedBy, String note) {
        this.applicationId = applicationId;
        this.oldStatus = oldStatus == null ? null : oldStatus.name();
        this.newStatus = newStatus.name();
        this.changedBy = changedBy;
        this.note = note;
    }

    /** e.g. "2026-11-20 10:15   Under review, by emp004" */
    public String describe() {
        String when = changeDate == null || changeDate.length() < 16 ? String.valueOf(changeDate) : changeDate.substring(0, 16);
        return when + "   " + label(newStatus) + ", by " + changedBy
                + (note == null || note.isBlank() ? "" : ". " + note);
    }

    private static String label(String status) {
        try {
            return ApplicationStatus.valueOf(status).label();
        } catch (IllegalArgumentException | NullPointerException e) {
            return String.valueOf(status);
        }
    }

    public int getId() { return id; }
    public void setId(int v) { this.id = v; }
    public int getApplicationId() { return applicationId; }
    public void setApplicationId(int v) { this.applicationId = v; }
    public String getOldStatus() { return oldStatus; }
    public void setOldStatus(String v) { this.oldStatus = v; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String v) { this.newStatus = v; }
    public String getChangedBy() { return changedBy; }
    public void setChangedBy(String v) { this.changedBy = v; }
    public String getChangeDate() { return changeDate; }
    public void setChangeDate(String v) { this.changeDate = v; }
    public String getNote() { return note; }
    public void setNote(String v) { this.note = v; }
}
