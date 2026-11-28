package com.gsms.ui.officer;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.Disbursement;
import com.gsms.service.ApplicationService;
import com.gsms.service.DisbursementService;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;

/** Approved applications waiting for payment, and the department's payment history. */
public class DisbursementScreen {

    private final DashboardShell shell;
    private final DisbursementService payments = new DisbursementService();
    private TableView<Application> waiting;

    public DisbursementScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        waiting = Ui.table("Nothing is waiting for payment.");
        waiting.getColumns().add(Ui.col("#", Application::getId, 50));
        waiting.getColumns().add(Ui.col("Applicant", Application::getCitizenName, 180));
        waiting.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 220));
        waiting.getColumns().add(Ui.col("Approved on", a -> Fmt.date(a.getDecisionDate()), 110));
        waiting.getColumns().add(Ui.numberCol("Amount", Application::getBenefitAmount, Fmt::money, 120));
        waiting.getColumns().add(Ui.col("Approved by", Application::getOfficerName, 160));
        waiting.setItems(FXCollections.observableArrayList(new ApplicationService().awaitingDisbursement()));
        waiting.setPrefHeight(230);

        Button pay = Ui.button("Disburse selected", "success");
        pay.disableProperty().bind(waiting.getSelectionModel().selectedItemProperty().isNull());
        pay.setOnAction(e -> disburseSelected());

        TableView<Disbursement> history = Ui.table("No payments yet.");
        history.getColumns().add(Ui.col("Date", d -> Fmt.date(d.getDisbursementDate()), 100));
        history.getColumns().add(Ui.col("App #", Disbursement::getApplicationId, 60));
        history.getColumns().add(Ui.col("Beneficiary", Disbursement::getCitizenName, 170));
        history.getColumns().add(Ui.col("Scheme", Disbursement::getSchemeName, 200));
        history.getColumns().add(Ui.numberCol("Amount", Disbursement::getAmount, Fmt::money, 110));
        history.getColumns().add(Ui.col("Transaction ref", Disbursement::getTransactionRef, 180));
        history.getColumns().add(Ui.col("Status", Disbursement::getStatus, 90));
        history.setItems(FXCollections.observableArrayList(payments.departmentPayments()));

        return Ui.page("Disbursement",
                "Paying records the payment, deducts the fund pool and marks the application Disbursed, all in one transaction.",
                Ui.sectionTitle("Approved, awaiting payment"), waiting, Ui.row(pay),
                Ui.sectionTitle("Payments made by your department"), history);
    }

    public void disburseSelected() {
        Application a = waiting.getSelectionModel().getSelectedItem();
        if (a == null || !AlertHelper.confirm("Pay " + Fmt.money(a.getBenefitAmount()) + " to " + a.getCitizenName() + "?",
                "This sends the payment for application #" + a.getId() + " and cannot be undone.")) {
            return;
        }
        try {
            Disbursement d = payments.disburse(a.getId());
            AlertHelper.info("Payment sent", Fmt.money(d.getAmount()) + " paid to " + d.getCitizenName()
                    + ".\nTransaction reference: " + d.getTransactionRef());
            shell.refresh();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    public TableView<Application> getWaiting() {
        return waiting;
    }
}
