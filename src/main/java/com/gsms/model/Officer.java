package com.gsms.model;

import java.time.LocalDate;

public class Officer extends Person {

    private String employeeCode;
    private int departmentId;
    private String departmentName;   // filled by joins, for display
    private String designation;
    private String assignedDistrict;
    private String assignedState;
    private LocalDate joinDate;
    private boolean active = true;

    @Override
    public Role getRole() {
        return Role.OFFICER;
    }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String v) { this.employeeCode = v; }
    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int v) { this.departmentId = v; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String v) { this.departmentName = v; }
    public String getDesignation() { return designation; }
    public void setDesignation(String v) { this.designation = v; }
    public String getAssignedDistrict() { return assignedDistrict; }
    public void setAssignedDistrict(String v) { this.assignedDistrict = v; }
    public String getAssignedState() { return assignedState; }
    public void setAssignedState(String v) { this.assignedState = v; }
    public LocalDate getJoinDate() { return joinDate; }
    public void setJoinDate(LocalDate v) { this.joinDate = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
}
