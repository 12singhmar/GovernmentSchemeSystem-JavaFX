package com.gsms.ui.admin;

import com.gsms.ui.common.DashboardShell;

public class AdminDashboard {

    public DashboardShell build() {
        DashboardShell shell = new DashboardShell("Administrator");
        shell.section("Administrator")
                .page("Overview", () -> new AdminHomeScreen().build())
                .section("Manage")
                .page("Departments", () -> new DepartmentsScreen().build())
                .page("Schemes & Rules", () -> new SchemesScreen().build())
                .page("Fund Pools", () -> new FundPoolScreen().build())
                .page("Officers", () -> new OfficersScreen().build())
                .page("Citizens", () -> new CitizensScreen().build())
                .section("Monitor")
                .page("Audit Log", () -> new AuditLogScreen().build())
                .page("Reports", () -> new ReportsScreen().build());
        return shell.openFirst();
    }
}
