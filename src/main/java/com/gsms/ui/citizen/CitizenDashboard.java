package com.gsms.ui.citizen;

import com.gsms.ui.common.DashboardShell;

public class CitizenDashboard {

    public DashboardShell build() {
        DashboardShell shell = new DashboardShell("Citizen");
        shell.section("Citizen")
                .page("Overview", () -> new CitizenHomeScreen(shell).build())
                .page("My Profile", () -> new ProfileScreen().build())
                .page("Browse Schemes", () -> new BrowseSchemesScreen(shell).build())
                .page("My Applications", () -> new MyApplicationsScreen().build())
                .page("My Payments", () -> new MyPaymentsScreen().build())
                .page("My Documents", () -> new MyDocumentsScreen().build());
        return shell.openFirst();
    }
}
