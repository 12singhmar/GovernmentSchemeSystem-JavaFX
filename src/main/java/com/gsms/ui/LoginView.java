package com.gsms.ui;

import com.gsms.exception.GsmsException;
import com.gsms.service.AuthService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Navigator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

// One login screen for all three roles; the account's role decides which dashboard opens.
public class LoginView {

    private final AuthService auth = new AuthService();

    private TextField username;
    private PasswordField password;
    private Label error;

    public Parent build() {
        Label heading = new Label("Sign in");
        heading.getStyleClass().add("login-heading");
        Label hint = new Label("For citizens, officers and administrators");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);

        username = new TextField();
        password = new PasswordField();
        error = new Label();
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        Button login = new Button("Sign In \u2192");
        login.getStyleClass().add("primary");
        login.setDefaultButton(true);
        login.setOnAction(e -> attemptLogin());

        Hyperlink register = new Hyperlink("New citizen? Register");
        register.setOnAction(e -> Navigator.showRegister());

        VBox form = new VBox(heading, hint, formLabel("Username"), username, formLabel("Password"), password,
                error, new HBox(14, login, register));
        ((HBox) form.getChildren().get(form.getChildren().size() - 1)).setAlignment(Pos.CENTER_LEFT);
        form.getStyleClass().add("login-form");
        form.setMaxWidth(380);
        form.setMaxHeight(VBox.USE_PREF_SIZE);

        login.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(login, javafx.scene.layout.Priority.ALWAYS);
        form.setMinWidth(360);
        VBox centre = new VBox(form);
        centre.setAlignment(Pos.TOP_CENTER);
        centre.setPadding(new Insets(70, 0, 0, 0));

        BorderPane root = new BorderPane();
        root.getStyleClass().add("login-page");
        root.setTop(Ui.masthead());
        root.setCenter(centre);
        return root;
    }

    private static Label formLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("form-label");
        return l;
    }

    private void attemptLogin() {
        try {
            auth.login(username.getText(), password.getText());
            Navigator.showDashboard();
        } catch (GsmsException e) {
            error.setText(e.getMessage());
            password.clear();
            password.requestFocus();
        }
    }
}
