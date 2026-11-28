package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.Citizen;
import com.gsms.model.Disbursement;
import com.gsms.service.ApplicationService;
import com.gsms.service.CitizenService;
import com.gsms.service.DisbursementService;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CitizenHomeScreen {

    private final DashboardShell shell;

    public CitizenHomeScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        Citizen me = new CitizenService().myProfile();
        List<Application> apps = new ApplicationService().myApplications();
        List<Disbursement> paid = new DisbursementService().myPayments();

        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (Application a : apps) {
            counts.merge(a.getStatus(), 1, Integer::sum);
        }
        double total = 0;
        for (Disbursement d : paid) {
            total += d.getAmount();
        }
        int pending = counts.getOrDefault(ApplicationStatus.SUBMITTED, 0)
                + counts.getOrDefault(ApplicationStatus.UNDER_REVIEW, 0);

        HBox stats = new HBox(12,
                Ui.statCard("Applications", String.valueOf(apps.size())),
                Ui.statCard("Waiting for decision", String.valueOf(pending)),
                Ui.statCard("Approved / paid", String.valueOf(counts.getOrDefault(ApplicationStatus.APPROVED, 0)
                        + counts.getOrDefault(ApplicationStatus.DISBURSED, 0))),
                Ui.statCard("Received so far", Fmt.money(total)));

        Label verified = new Label(me.isVerified() ? "Profile verified" : "Profile not yet verified by the administrator");
        verified.getStyleClass().add(me.isVerified() ? "ok" : "warn");

        Button browse = Ui.button("Browse schemes", "primary");
        browse.setOnAction(e -> shell.open("Browse Schemes"));
        Button mine = new Button("Track my applications");
        mine.setOnAction(e -> shell.open("My Applications"));

        return Ui.page("Welcome, " + me.getFullName(),
                me.getVillageTown() + ", " + me.getDistrict() + ", " + me.getState() + "   •   Age " + me.getAge()
                        + "   •   " + me.getCategory() + "   •   " + me.getLocationType().toLowerCase(),
                stats,
                Ui.card(Ui.sectionTitle("Your account"), verified,
                        Ui.muted("Find schemes you qualify for, check eligibility instantly, apply, and follow each application "
                                + "from submission to payment.")),
                Ui.row(browse, mine));
    }
}
