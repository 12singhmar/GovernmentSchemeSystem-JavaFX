package com.gsms.ui;

import com.gsms.exception.GsmsException;
import com.gsms.service.AuthService;
import com.gsms.util.ConfigLoader;
import com.gsms.util.Navigator;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** One login screen for all three roles; the account's role decides which dashboard opens. */
public class LoginView {

    private final AuthService auth = new AuthService();

    private TextField username;
    private PasswordField password;
    private Label error;

    public Parent build() {
        Label title = new Label(ConfigLoader.get("app.title", "GSMS"));
        title.getStyleClass().add("login-title");
        title.setWrapText(true);
        Label subtitle = new Label("Sign in as a citizen, officer or administrator");
        subtitle.getStyleClass().add("muted");

        username = new TextField();
        username.setPromptText("Username");
        username.setId("login-username");
        password = new PasswordField();
        password.setPromptText("Password");
        password.setId("login-password");
        error = new Label();
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        Button login = new Button("Login");
        login.getStyleClass().add("primary");
        login.setDefaultButton(true);
        login.setMaxWidth(Double.MAX_VALUE);
        login.setOnAction(e -> attemptLogin());

        Hyperlink register = new Hyperlink("New here? Register as Citizen");
        register.setOnAction(e -> Navigator.showRegister());

        Label hint = new Label("Demo logins: admin / admin123   •   emp003 / officer123   •   ramu / citizen123");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        VBox card = new VBox(title, subtitle, username, password, error, login, register, hint);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(400);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        card.setAlignment(Pos.CENTER_LEFT);

        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-bg");
        return root;
    }

    /** Package-visible so the screenshot tour can drive it. */
    public void fill(String user, String pass) {
        username.setText(user);
        password.setText(pass);
    }

    void attemptLogin() {
        try {
            auth.login(username.getText(), password.getText());
            Navigator.showDashboard();
        } catch (GsmsException e) {
            error.setText(e.getMessage());
            password.clear();
            password.requestFocus();
        }
    }

    public void submit() {
        attemptLogin();
    }
}
