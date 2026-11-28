package com.gsms.ui;

import com.gsms.exception.GsmsException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Citizen;
import com.gsms.service.AuthService;
import com.gsms.ui.common.CitizenForm;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Navigator;
import com.gsms.util.Validator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/** Citizen self-registration: profile and login are created together. */
public class RegisterView {

    private final AuthService auth = new AuthService();
    private final CitizenForm form = new CitizenForm();
    private final TextField aadhaar = Ui.field("12 digits");
    private final ComboBox<String> gender = new ComboBox<>();
    private final DatePicker dob = new DatePicker();
    private final TextField username = Ui.field("3-30 letters, digits or _");
    private final PasswordField password = new PasswordField();
    private final PasswordField confirm = new PasswordField();

    public Parent build() {
        gender.getItems().addAll("F", "M");
        gender.setPromptText("F / M");
        dob.setPromptText("dd-mm-yyyy");
        dob.setValue(LocalDate.now().minusYears(30));
        password.setPromptText("At least 6 characters");

        GridPane g = Ui.wideForm();
        int row = 0;
        g.add(Ui.sectionTitle("Identity"), 0, row++, 4, 1);
        Ui.put(g, row, 0, "Aadhaar number *", aadhaar);
        Ui.put(g, row++, 1, "Gender *", gender);
        Ui.put(g, row++, 0, "Date of birth *", dob);
        g.add(Ui.sectionTitle("Profile"), 0, row++, 4, 1);
        row = form.addTo(g, row);
        g.add(Ui.sectionTitle("Login"), 0, row++, 4, 1);
        Ui.put(g, row, 0, "Username *", username);
        Ui.put(g, row++, 1, "Password *", password);
        Ui.put(g, row++, 1, "Confirm password *", confirm);

        Button register = Ui.button("Register", "primary");
        register.setDefaultButton(true);
        register.setOnAction(e -> submit());
        Button back = new Button("Back to login");
        back.setOnAction(e -> Navigator.showLogin());

        VBox card = new VBox(12, Ui.pageTitle("Register as Citizen"),
                Ui.muted("Fields marked * are required. This is fictional demo data only; do not enter real Aadhaar or bank details."),
                g, Ui.row(register, back));
        card.getStyleClass().add("login-card");
        card.setMaxWidth(860);
        card.setMaxHeight(VBox.USE_PREF_SIZE);

        StackPane centre = new StackPane(card);
        centre.setPadding(new Insets(24));
        StackPane.setAlignment(card, Pos.TOP_CENTER);
        ScrollPane scroll = new ScrollPane(centre);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("login-bg");
        scroll.setStyle("-fx-background: transparent; -fx-background-color: linear-gradient(to bottom right, #1f3a5f, #3b6ea5);");
        return scroll;
    }

    private void submit() {
        Citizen c = new Citizen();
        Validator numbers = new Validator();
        form.copyInto(c, numbers);
        c.setAadhaarNumber(aadhaar.getText() == null ? null : aadhaar.getText().trim());
        c.setGender(gender.getValue());
        c.setDateOfBirth(dob.getValue());
        try {
            numbers.throwIfInvalid();
            auth.registerCitizen(c, username.getText(), password.getText(), confirm.getText());
            AlertHelper.info("Registration complete", "You can now log in as " + username.getText().trim() + ".");
            Navigator.showLogin();
        } catch (ValidationException e) {
            AlertHelper.showError(e);
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
