package com.gsms.ui.officer;

import com.gsms.ui.common.DashboardShell;

public class OfficerDashboard {

    public DashboardShell build() {
        DashboardShell shell = new DashboardShell("Officer");
        shell.section("Officer")
                .page("Overview", () -> new OfficerHomeScreen(shell).build())
                .page("Pending Applications", () -> new PendingApplicationsScreen(shell).build())
                .page("Processed Applications", () -> new ProcessedApplicationsScreen().build())
                .page("Disbursement", () -> new DisbursementScreen(shell).build());
        return shell.openFirst();
    }
}
