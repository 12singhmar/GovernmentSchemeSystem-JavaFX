package com.gsms.model;

public class UserAccount {

    private int userId;
    private String username;
    private String password;      // plain text: academic demo only (report: known limitations)
    private Role role;
    private Integer citizenId;
    private Integer officerId;
    private boolean active = true;
    private String lastLogin;

    public int getUserId() { return userId; }
    public void setUserId(int v) { this.userId = v; }
    public String getUsername() { return username; }
    public void setUsername(String v) { this.username = v; }
    public String getPassword() { return password; }
    public void setPassword(String v) { this.password = v; }
    public Role getRole() { return role; }
    public void setRole(Role v) { this.role = v; }
    public Integer getCitizenId() { return citizenId; }
    public void setCitizenId(Integer v) { this.citizenId = v; }
    public Integer getOfficerId() { return officerId; }
    public void setOfficerId(Integer v) { this.officerId = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
    public String getLastLogin() { return lastLogin; }
    public void setLastLogin(String v) { this.lastLogin = v; }
}
