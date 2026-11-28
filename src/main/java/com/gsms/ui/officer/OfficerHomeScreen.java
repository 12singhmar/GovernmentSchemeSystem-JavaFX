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
import com.gsms.util.Fmt;
import com.gsms.util.Session;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.ArrayList;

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
        int toPay = apps.awaitingDisbursement().size();
        int processed = apps.processedForMyDepartment().size();

        HBox stats = new HBox(12,
                Ui.statCard("New (not opened)", String.valueOf(submitted)),
                Ui.statCard("Under review", String.valueOf(pending.size() - submitted)),
                Ui.statCard("Approved, awaiting payment", String.valueOf(toPay)),
                Ui.statCard("Processed", String.valueOf(processed)));

        List<Scheme> mine = new ArrayList<>();
        for (Scheme s : new SchemeService().allSchemes()) {
            if (s.getDepartmentId() == me.getDepartmentId()) {
                mine.add(s);
            }
        }
        TableView<Scheme> pools = Ui.table("Your department has no schemes.");
        pools.getColumns().add(Ui.col("Scheme", Scheme::getName, 230));
        pools.getColumns().add(Ui.col("Budget", s -> Fmt.money(s.getFundPool().getTotalBudget()), 170));
        pools.getColumns().add(Ui.col("Remaining", s -> Fmt.money(s.getFundPool().getRemaining()), 170));
        TableColumn<Scheme, Double> used = new TableColumn<>("Used");
        used.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(
                c.getValue().getFundPool().getUtilisationPercent()));
        used.setCellFactory(c -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();

            @Override
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    bar.setProgress(v / 100.0);
                    bar.setPrefWidth(90);
                    setGraphic(bar);
                    setText(Fmt.percent(v));
                }
            }
        });
        used.setPrefWidth(170);
        pools.getColumns().add(used);
        pools.setItems(FXCollections.observableArrayList(mine));
        pools.setPrefHeight(200);

        Button review = Ui.button("Review pending applications", "primary");
        review.setOnAction(e -> shell.open("Pending Applications"));

        return Ui.page("Welcome, " + me.getFullName(),
                Ui.orDash(me.getDesignation()) + "   •   " + me.getDepartmentName() + "   •   "
                        + Ui.orDash(me.getAssignedDistrict()) + ", " + Ui.orDash(me.getAssignedState()),
                stats, Ui.sectionTitle("Fund pools of your department's schemes"), pools, Ui.row(review));
    }
}
