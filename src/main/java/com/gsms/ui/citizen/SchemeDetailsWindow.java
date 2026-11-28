package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.EligibilityResult;
import com.gsms.model.Scheme;
import com.gsms.service.ApplicationService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import com.gsms.util.Navigator;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/** Scheme details, the citizen's eligibility result, and the Apply form. */
public class SchemeDetailsWindow {

    private final Scheme scheme;
    private final Runnable afterApply;
    private final ApplicationService apps = new ApplicationService();
    private Stage stage;
    private TextArea remarks;

    public SchemeDetailsWindow(Scheme scheme, Runnable afterApply) {
        this.scheme = scheme;
        this.afterApply = afterApply;
    }

    public void show() throws GsmsException {
        EligibilityResult result = apps.checkMyEligibility(scheme.getId());

        GridPane info = Ui.form();
        Ui.addRow(info, "Code", new Label(scheme.getCode()));
        Ui.addRow(info, "Department", new Label(scheme.getDepartmentName()));
        Ui.addRow(info, "Type", new Label(scheme.getSchemeType()));
        Ui.addRow(info, "Launched", new Label(Fmt.date(scheme.getLaunchDate())));
        Ui.addRow(info, "Closes", new Label(scheme.getEndDate() == null ? "Open-ended" : Fmt.date(scheme.getEndDate())));
        Ui.addRow(info, "Benefit", new Label(Fmt.money(scheme.getBaseBenefitAmount()) + " base, up to "
                + Fmt.money(scheme.getMaxBenefitAmount())));
        Label rules = new Label(scheme.getRule() == null ? "Not set" : scheme.getRule().describe());
        rules.setWrapText(true);
        Ui.addRow(info, "Who can apply", rules);

        Label description = new Label(scheme.getDescription());
        description.setWrapText(true);

        VBox verdict = new VBox(4);
        if (result.isEligible()) {
            verdict.getStyleClass().add("eligible-box");
            Label ok = new Label("✔  You are eligible for this scheme");
            ok.getStyleClass().add("ok");
            verdict.getChildren().addAll(ok,
                    new Label("Estimated benefit if approved: " + Fmt.money(apps.estimateMyBenefit(scheme.getId()))));
        } else {
            verdict.getStyleClass().add("ineligible-box");
            Label bad = new Label("✖  You are not eligible");
            bad.getStyleClass().add("bad");
            verdict.getChildren().add(bad);
            for (String reason : result.getFailures()) {
                Label l = new Label("•  " + reason);
                l.setWrapText(true);
                verdict.getChildren().add(l);
            }
        }

        remarks = new TextArea();
        remarks.setPromptText("Optional note for the reviewing officer");
        remarks.setPrefRowCount(3);
        remarks.setWrapText(true);

        Button apply = Ui.button("Apply for this scheme", "primary");
        apply.setOnAction(e -> apply());
        Button close = new Button("Close");
        close.setOnAction(e -> stage.close());

        VBox root = new VBox(12, Ui.pageTitle(scheme.getName()), description, Ui.card(info), verdict,
                Ui.sectionTitle("Apply"), remarks, Ui.row(apply, close));
        root.getStyleClass().add("content");
        root.setPrefWidth(620);

        stage = new Stage();
        stage.initOwner(Navigator.getStage());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Scheme details - " + scheme.getName());
        Scene scene = new Scene(root);
        Navigator.applyStyles(scene);
        stage.setScene(scene);
        stage.show();
    }

    // Apply is not disabled for ineligible citizens: the service throws NotEligibleException and we show it.
    private void apply() {
        try {
            Application a = apps.apply(scheme.getId(), remarks.getText());
            AlertHelper.info("Application submitted",
                    "Application #" + a.getId() + " for " + scheme.getName() + " has been submitted.\n"
                            + "Priority score: " + (int) a.getPriorityScore() + ". You can track it under My Applications.");
            stage.close();
            afterApply.run();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
