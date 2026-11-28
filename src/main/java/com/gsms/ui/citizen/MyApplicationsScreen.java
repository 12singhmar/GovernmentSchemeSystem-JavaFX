package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.AuditEntry;
import com.gsms.service.ApplicationService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;

/** Status tracking: the citizen's applications, with the full history of the selected one. */
public class MyApplicationsScreen {

    private final ApplicationService apps = new ApplicationService();

    public Node build() throws GsmsException {
        TableView<Application> table = Ui.table("You have not applied for any scheme yet.");
        table.getColumns().add(Ui.col("#", Application::getId, 50));
        table.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 210));
        table.getColumns().add(Ui.col("Applied on", a -> Fmt.date(a.getApplyDate()), 100));
        table.getColumns().add(Ui.statusCol(Application::getStatus));
        table.getColumns().add(Ui.col("Benefit", a -> Fmt.money(a.getBenefitAmount()), 110));
        table.getColumns().add(Ui.col("Decided on", a -> Fmt.date(a.getDecisionDate()), 100));
        table.getColumns().add(Ui.col("Officer", Application::getOfficerName, 150));
        table.getColumns().add(Ui.col("Reason / remarks",
                a -> a.getRejectionReason() != null ? a.getRejectionReason() : a.getRemarks(), 220));
        table.setItems(FXCollections.observableArrayList(apps.myApplications()));

        ListView<String> history = new ListView<>();
        history.setPrefHeight(150);
        history.setPlaceholder(new Label("Select an application to see its history."));
        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            history.getItems().clear();
            if (sel != null) {
                try {
                    for (AuditEntry e : apps.history(sel.getId())) {
                        history.getItems().add(e.describe());
                    }
                } catch (GsmsException e) {
                    AlertHelper.showError(e);
                }
            }
        });
        if (!table.getItems().isEmpty()) {
            table.getSelectionModel().selectFirst();
        }
        return Ui.page("My Applications", "Submitted → Under review → Approved → Disbursed (or Rejected with a reason).",
                table, Ui.sectionTitle("History of the selected application"), history);
    }
}
