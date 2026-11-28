package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.Citizen;
import com.gsms.service.CitizenService;
import com.gsms.ui.common.CitizenForm;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import com.gsms.util.Validator;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

public class ProfileScreen {

    private final CitizenService service = new CitizenService();
    private final CitizenForm form = new CitizenForm();

    public Node build() throws GsmsException {
        Citizen me = service.myProfile();
        form.load(me);

        GridPane identity = Ui.wideForm();
        Ui.put(identity, 0, 0, "Aadhaar", new Label(me.getMaskedAadhaar()));
        Ui.put(identity, 0, 1, "Gender", new Label("F".equals(me.getGender()) ? "Female" : "Male"));
        Ui.put(identity, 1, 0, "Date of birth", new Label(Fmt.date(me.getDateOfBirth()) + "  (age " + me.getAge() + ")"));
        Ui.put(identity, 1, 1, "Registered on", new Label(Fmt.date(me.getRegistrationDate())));
        Label verified = new Label(me.isVerified() ? "Verified" : "Not verified");
        verified.getStyleClass().add(me.isVerified() ? "ok" : "warn");
        Ui.put(identity, 2, 0, "Verification", verified);

        GridPane editable = Ui.wideForm();
        form.addTo(editable, 0);

        Button save = Ui.button("Save changes", "primary");
        save.setOnAction(e -> save());

        return Ui.page("My Profile", "Income, category, location and land are used for eligibility checks, so keep them up to date.",
                Ui.card(Ui.sectionTitle("Identity (cannot be changed)"), identity),
                Ui.card(Ui.sectionTitle("Details"), editable, Ui.row(save)));
    }

    private void save() {
        Citizen edited = new Citizen();
        Validator numbers = new Validator();
        form.copyInto(edited, numbers);
        try {
            numbers.throwIfInvalid();
            service.updateProfile(edited);
            AlertHelper.info("Profile saved", "Your details have been updated.");
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
