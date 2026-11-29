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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

// Scheme details, the citizen's eligibility result, and the Apply form.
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

        Label ministry = new Label(scheme.getDepartmentName());
        ministry.getStyleClass().add("ministry");
        Label title = new Label(scheme.getName());
        title.getStyleClass().add("scheme-name");
        HBox tags = new HBox(4);
        for (String t : BrowseSchemesScreen.tagsFor(scheme)) {
            tags.getChildren().add(Ui.tag(t));
        }
        Label description = new Label(scheme.getDescription());
        description.setWrapText(true);

        Label verdict = result.isEligible()
                ? Ui.verdict(true, "You are eligible. Estimated benefit "
                        + Fmt.money(apps.estimateMyBenefit(scheme.getId())))
                : Ui.verdict(false, "You do not meet " + result.getFailures().size()
                        + (result.getFailures().size() == 1 ? " rule" : " rules") + " for this scheme.");

        remarks = new TextArea();
        remarks.setPromptText("For example: house damaged in the 2026 floods");
        remarks.setPrefRowCount(3);
        remarks.setWrapText(true);

        Button apply = Ui.button("Apply Now", "primary");
        apply.setOnAction(e -> apply());
        Button close = new Button("Close");
        close.setOnAction(e -> stage.close());

        VBox header = new VBox(3, ministry, title, tags);
        VBox root = new VBox(12, header,
                Ui.sectionTitle("Eligibility"), Ui.ruleTable(result), verdict,
                Ui.sectionTitle("Details"), description, Ui.card(info),
                Ui.muted("Note to officer (optional)"), remarks, Ui.row(apply, close));
        root.getStyleClass().add("content");
        root.setPrefWidth(680);

        stage = new Stage();
        stage.initOwner(Navigator.getStage());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(scheme.getName());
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
                    "Reference number " + a.getReferenceNo() + ".\nYou can follow it under My Applications.");
            stage.close();
            afterApply.run();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
