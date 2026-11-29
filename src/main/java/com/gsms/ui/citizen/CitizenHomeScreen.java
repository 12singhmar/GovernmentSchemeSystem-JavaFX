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
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.util.List;

public class CitizenHomeScreen {

    private final DashboardShell shell;

    public CitizenHomeScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        Citizen me = new CitizenService().myProfile();
        List<Application> apps = new ApplicationService().myApplications();
        List<Disbursement> paid = new DisbursementService().myPayments();

        int waiting = 0;
        int approved = 0;
        for (Application a : apps) {
            if (a.getStatus() == ApplicationStatus.SUBMITTED || a.getStatus() == ApplicationStatus.UNDER_REVIEW) {
                waiting++;
            } else if (a.getStatus() == ApplicationStatus.APPROVED || a.getStatus() == ApplicationStatus.DISBURSED) {
                approved++;
            }
        }
        double received = 0;
        for (Disbursement d : paid) {
            received += d.getAmount();
        }

        Label about = Ui.muted(me.getVillageTown() + ", " + me.getDistrict() + ", " + me.getState()
                + ". Age " + me.getAge() + ", " + me.getCategory() + ", " + me.getLocationType().toLowerCase() + ".");
        Label verified = new Label(me.isVerified() ? "Profile verified" : "Profile not verified yet");
        verified.getStyleClass().add(me.isVerified() ? "ok" : "warn");

        TableView<Application> recent = Ui.table("You have not applied to any scheme yet.");
        recent.getColumns().add(Ui.col("Reference", Application::getReferenceNo, 155));
        recent.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 230));
        recent.getColumns().add(Ui.statusCol(Application::getStatus));
        recent.getColumns().add(Ui.col("Next step", a -> nextStep(a.getStatus()), 260));
        recent.setItems(FXCollections.observableArrayList(apps));
        Ui.fitRows(recent, apps.size());

        Button browse = Ui.button("Browse schemes", "primary");
        browse.setOnAction(e -> shell.open("Browse Schemes"));
        Button mine = new Button("Open my applications");
        mine.setOnAction(e -> shell.open("My Applications"));

        return Ui.page(me.getFullName(), null,
                about, verified,
                Ui.summaryRow("Applications", String.valueOf(apps.size()),
                        "Waiting for decision", String.valueOf(waiting),
                        "Approved", String.valueOf(approved),
                        "Received", Fmt.money(received)),
                Ui.sectionTitle("Your applications"), recent,
                Ui.row(browse, mine));
    }

    /** What the citizen can expect next, in plain words. */
    static String nextStep(ApplicationStatus s) {
        switch (s) {
            case SUBMITTED:
                return "Waiting for an officer to open it";
            case UNDER_REVIEW:
                return "An officer is checking your documents";
            case APPROVED:
                return "Payment will be sent to your bank account";
            case DISBURSED:
                return "Paid. Nothing more to do";
            default:
                return "Not approved. See the reason in My Applications";
        }
    }
}
