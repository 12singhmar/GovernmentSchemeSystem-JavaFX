package com.gsms.ui.officer;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.Officer;
import com.gsms.model.Scheme;
import com.gsms.service.ApplicationService;
import com.gsms.service.SchemeService;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.common.Ui;
import com.gsms.util.Session;
import javafx.scene.Node;
import javafx.scene.control.Button;

import java.util.ArrayList;
import java.util.List;

public class OfficerHomeScreen {

    private final DashboardShell shell;

    public OfficerHomeScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        Officer me = Session.requireOfficer();
        ApplicationService apps = new ApplicationService();
        List<Application> pending = apps.pendingForMyDepartment();
        int submitted = 0;
        for (Application a : pending) {
            if (a.getStatus() == ApplicationStatus.SUBMITTED) {
                submitted++;
            }
        }

        List<Scheme> mine = new ArrayList<>();
        for (Scheme s : new SchemeService().allSchemes()) {
            if (s.getDepartmentId() == me.getDepartmentId()) {
                mine.add(s);
            }
        }

        Button review = Ui.button("Open pending applications", "primary");
        review.setOnAction(e -> shell.open("Pending Applications"));

        return Ui.page(me.getFullName(),
                Ui.orDash(me.getDesignation()) + "  ·  " + me.getDepartmentName() + "  ·  "
                        + Ui.orDash(me.getAssignedDistrict()) + ", " + Ui.orDash(me.getAssignedState()),
                Ui.stats(
                        Ui.stat("New", String.valueOf(submitted), ""),
                        Ui.stat("Under review", String.valueOf(pending.size() - submitted), "amber"),
                        Ui.stat("Awaiting payment", String.valueOf(apps.awaitingDisbursement().size()), "green"),
                        Ui.stat("Decided", String.valueOf(apps.processedForMyDepartment().size()), "")),
                Ui.sectionTitle("Budget used by your department's schemes"),
                Ui.card(Ui.fundBars(mine)),
                Ui.row(review));
    }
}
