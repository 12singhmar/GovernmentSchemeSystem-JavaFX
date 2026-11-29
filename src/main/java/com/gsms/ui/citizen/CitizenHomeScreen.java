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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

public class CitizenHomeScreen {

    private final DashboardShell shell;
    private final ApplicationService service = new ApplicationService();

    public CitizenHomeScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        Citizen me = new CitizenService().myProfile();
        List<Application> apps = service.myApplications();
        List<Disbursement> paid = new DisbursementService().myPayments();

        int waiting = 0;
        int approved = 0;
        Application active = null;          // the newest application still waiting for a decision
        for (Application a : apps) {
            if (a.getStatus().isPending()) {
                waiting++;
                if (active == null) {
                    active = a;
                }
            } else if (a.getStatus() == ApplicationStatus.APPROVED || a.getStatus() == ApplicationStatus.DISBURSED) {
                approved++;
            }
        }
        double received = 0;
        for (Disbursement d : paid) {
            received += d.getAmount();
        }

        Label about = Ui.muted(me.getVillageTown() + ", " + me.getDistrict() + ", " + me.getState()
                + "  ·  " + me.getCategory() + "  ·  " + (me.getLocationType().equals("RURAL") ? "Rural" : "Urban"));
        Label verified = new Label(me.isVerified() ? "Profile verified" : "Profile not verified yet");
        verified.getStyleClass().add(me.isVerified() ? "ok" : "warn");

        HBox stats = Ui.stats(
                Ui.stat("Applications", String.valueOf(apps.size()), ""),
                Ui.stat("Under review", String.valueOf(waiting), "amber"),
                Ui.stat("Approved", String.valueOf(approved), "green"),
                Ui.stat("Received", Fmt.money(received), "green"));

        VBox content = new VBox(12, new HBox(12, about, verified), stats);

        if (active != null) {
            // progress of the application the citizen is most likely waiting on
            Label name = new Label(active.getSchemeName());
            name.setStyle("-fx-font-weight: bold; -fx-text-fill: #111827;");
            Label ref = new Label(active.getReferenceNo());
            ref.getStyleClass().addAll("mono", "muted");
            VBox card = Ui.card(new HBox(name, Ui.spacer(), ref), Ui.tracker(active.getStatus(), service.history(active.getId())));
            card.setSpacing(10);
            content.getChildren().addAll(Ui.sectionTitle("Current application"), card);
        }

        TableView<Application> all = Ui.table("You have not applied to any scheme yet.");
        all.getColumns().add(Ui.col("Reference", Application::getReferenceNo, 155));
        all.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 230));
        all.getColumns().add(Ui.statusCol(Application::getStatus));
        all.getColumns().add(Ui.col("Next step", a -> nextStep(a.getStatus()), 260));
        all.setItems(FXCollections.observableArrayList(apps));
        Ui.fitRows(all, apps.size());

        Button browse = Ui.button("Browse schemes", "primary");
        browse.setOnAction(e -> shell.open("Browse Schemes"));
        Button mine = new Button("Open my applications");
        mine.setOnAction(e -> shell.open("My Applications"));

        content.getChildren().addAll(Ui.sectionTitle("Your applications"), all, Ui.row(browse, mine));
        return Ui.page(me.getFullName(), null, content);
    }

    // What the citizen can expect next, in plain words.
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
