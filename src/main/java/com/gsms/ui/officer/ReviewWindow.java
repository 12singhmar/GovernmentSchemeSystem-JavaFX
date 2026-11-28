package com.gsms.ui.officer;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.AuditEntry;
import com.gsms.model.Citizen;
import com.gsms.model.CitizenDocument;
import com.gsms.model.Scheme;
import com.gsms.service.ApplicationService;
import com.gsms.service.CitizenService;
import com.gsms.service.ReviewDetails;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import com.gsms.util.Navigator;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/** Application Review: applicant, scheme rules, live eligibility result, documents, history and the decision. */
public class ReviewWindow {

    private final int applicationId;
    private final Runnable afterDecision;
    private final ApplicationService apps = new ApplicationService();
    private final CitizenService citizens = new CitizenService();
    private Stage stage;
    private TextArea remarks;
    private TableView<CitizenDocument> docs;
    private ReviewDetails details;

    public ReviewWindow(int applicationId, Runnable afterDecision) {
        this.applicationId = applicationId;
        this.afterDecision = afterDecision;
    }

    public void show() throws GsmsException {
        details = apps.openForReview(applicationId);   // SUBMITTED becomes UNDER_REVIEW here
        Application a = details.getApplication();
        Citizen c = details.getApplicant();
        Scheme s = details.getScheme();

        GridPane who = Ui.form();
        Ui.addRow(who, "Name", new Label(c.getFullName()));
        Ui.addRow(who, "Aadhaar", new Label(c.getMaskedAadhaar() + (c.isVerified() ? "   (profile verified)" : "   (profile NOT verified)")));
        Ui.addRow(who, "Gender / age", new Label(("F".equals(c.getGender()) ? "Female" : "Male") + ", " + c.getAge()));
        Ui.addRow(who, "Category", new Label(c.getCategory()));
        Ui.addRow(who, "Annual income", new Label(Fmt.money(c.getAnnualIncome())));
        Ui.addRow(who, "Occupation / land", new Label(Ui.orDash(c.getOccupation()) + ", " + c.getLandHoldingAcres() + " acres"));
        Ui.addRow(who, "Address", new Label(c.getVillageTown() + ", " + c.getDistrict() + ", " + c.getState()
                + " (" + c.getLocationType().toLowerCase() + ")"));
        Ui.addRow(who, "Bank", new Label(c.getBankAccount() + " / " + c.getIfscCode()));

        GridPane scheme = Ui.form();
        Ui.addRow(scheme, "Scheme", new Label(s.getName() + " (" + s.getCode() + ")"));
        Label rules = new Label(s.getRule() == null ? "Not set" : s.getRule().describe());
        rules.setWrapText(true);
        Ui.addRow(scheme, "Rules", rules);
        Ui.addRow(scheme, "Fund remaining", new Label(Fmt.money(s.getFundPool().getRemaining())));
        Ui.addRow(scheme, "Applied on", new Label(Fmt.date(a.getApplyDate()) + "   •   priority " + (int) a.getPriorityScore()));
        Ui.addRow(scheme, "Applicant note", new Label(Ui.orDash(a.getRemarks())));

        VBox verdict = new VBox(4);
        if (details.getEligibility().isEligible()) {
            verdict.getStyleClass().add("eligible-box");
            Label ok = new Label("✔  Eligible. Benefit if approved: " + Fmt.money(details.getBenefitIfApproved()));
            ok.getStyleClass().add("ok");
            verdict.getChildren().add(ok);
            if (!s.getFundPool().canPay(details.getBenefitIfApproved())) {
                Label low = new Label("⚠  The fund pool cannot cover this amount; approval will be refused.");
                low.getStyleClass().add("bad");
                verdict.getChildren().add(low);
            }
        } else {
            verdict.getStyleClass().add("ineligible-box");
            Label bad = new Label("✖  Not eligible any more");
            bad.getStyleClass().add("bad");
            verdict.getChildren().add(bad);
            for (String r : details.getEligibility().getFailures()) {
                verdict.getChildren().add(new Label("•  " + r));
            }
        }

        docs = Ui.table("The applicant has not added any documents.");
        docs.getColumns().add(Ui.col("Document", CitizenDocument::getDocType, 130));
        docs.getColumns().add(Ui.col("Number", CitizenDocument::getDocNumber, 150));
        docs.getColumns().add(Ui.col("Status", CitizenDocument::getStatus, 90));
        docs.setItems(FXCollections.observableArrayList(details.getDocuments()));
        docs.setPrefHeight(150);
        Button verify = new Button("Mark verified");
        Button rejectDoc = new Button("Mark rejected");
        verify.disableProperty().bind(docs.getSelectionModel().selectedItemProperty().isNull());
        rejectDoc.disableProperty().bind(docs.getSelectionModel().selectedItemProperty().isNull());
        verify.setOnAction(e -> setDocStatus("VERIFIED"));
        rejectDoc.setOnAction(e -> setDocStatus("REJECTED"));

        ListView<String> history = new ListView<>();
        for (AuditEntry h : details.getHistory()) {
            history.getItems().add(h.describe());
        }
        history.setPrefHeight(110);

        remarks = new TextArea();
        remarks.setPromptText("Remarks (required when rejecting: this becomes the reason the citizen sees)");
        remarks.setPrefRowCount(2);
        remarks.setWrapText(true);

        Button approve = Ui.button("Approve", "primary");
        Button approvePay = Ui.button("Approve & disburse now", "success");
        Button reject = Ui.button("Reject", "danger");
        Button close = new Button("Close");
        boolean decidable = a.getStatus().isPending();
        approve.setDisable(!decidable);
        approvePay.setDisable(!decidable);
        reject.setDisable(!decidable);
        approve.setOnAction(e -> approve(false));
        approvePay.setOnAction(e -> approve(true));
        reject.setOnAction(e -> reject());
        close.setOnAction(e -> stage.close());

        VBox left = new VBox(10, Ui.sectionTitle("Applicant"), Ui.card(who), Ui.sectionTitle("Documents"), docs,
                Ui.row(verify, rejectDoc));
        VBox right = new VBox(10, Ui.sectionTitle("Scheme"), Ui.card(scheme), verdict, Ui.sectionTitle("History"), history);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        left.setPrefWidth(460);
        right.setPrefWidth(460);

        Label status = new Label("Status: " + a.getStatus().label());
        status.getStyleClass().add("status-" + a.getStatus().name());
        VBox root = new VBox(12, Ui.row(Ui.pageTitle("Application #" + a.getId()), Ui.spacer(), status),
                new HBox(16, left, right), Ui.sectionTitle("Decision"), remarks, Ui.row(approve, approvePay, reject, Ui.spacer(), close));
        root.getStyleClass().add("content");

        stage = new Stage();
        stage.initOwner(Navigator.getStage());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Review application #" + a.getId());
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        Scene scene = new Scene(scroll, 1000, 790);
        Navigator.applyStyles(scene);
        stage.setScene(scene);
        stage.setOnHidden(e -> afterDecision.run());
        stage.show();
    }

    private void setDocStatus(String status) {
        CitizenDocument d = docs.getSelectionModel().getSelectedItem();
        try {
            citizens.setDocumentStatus(d.getId(), status);
            docs.setItems(FXCollections.observableArrayList(citizens.documentsOf(details.getApplicant().getId())));
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void approve(boolean disburseNow) {
        try {
            Application done = apps.approve(applicationId, remarks.getText(), disburseNow);
            AlertHelper.info(done.getStatus() == ApplicationStatus.DISBURSED ? "Approved and paid" : "Approved",
                    "Application #" + done.getId() + " approved for " + Fmt.money(done.getBenefitAmount())
                            + (done.getStatus() == ApplicationStatus.DISBURSED
                            ? ". The payment has been sent and the fund pool updated."
                            : ". Pay it from the Disbursement screen."));
            stage.close();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void reject() {
        try {
            apps.reject(applicationId, remarks.getText());
            AlertHelper.info("Rejected", "Application #" + applicationId + " was rejected. The citizen can see your reason.");
            stage.close();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
