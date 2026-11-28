package com.gsms.util;

import com.gsms.ui.LoginView;
import com.gsms.ui.RegisterView;
import com.gsms.ui.admin.AdminDashboard;
import com.gsms.ui.citizen.CitizenDashboard;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.officer.OfficerDashboard;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

/** Swaps the main window between the login screen, registration and the role's dashboard. */
public final class Navigator {

    private static Stage stage;
    private static DashboardShell currentDashboard;

    private Navigator() {
    }

    public static void init(Stage primary) {
        stage = primary;
        stage.setTitle(ConfigLoader.get("app.title", "Government Scheme Management System"));
        stage.setMinWidth(1000);
        stage.setMinHeight(660);
    }

    public static Stage getStage() {
        return stage;
    }

    public static DashboardShell getCurrentDashboard() {
        return currentDashboard;
    }

    public static void showLogin() {
        currentDashboard = null;
        setRoot(new LoginView().build());
    }

    public static void showRegister() {
        setRoot(new RegisterView().build());
    }

    /** The logged-in user's role decides which dashboard opens. */
    public static void showDashboard() {
        switch (Session.getAccount().getRole()) {
            case CITIZEN:
                currentDashboard = new CitizenDashboard().build();
                break;
            case OFFICER:
                currentDashboard = new OfficerDashboard().build();
                break;
            default:
                currentDashboard = new AdminDashboard().build();
        }
        setRoot(currentDashboard.getRoot());
    }

    private static void setRoot(Parent root) {
        if (stage.getScene() == null) {
            Scene scene = new Scene(root, 1220, 760);
            applyStyles(scene);
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
    }

    public static void applyStyles(Scene scene) {
        URL css = Navigator.class.getResource("/css/app.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
    }
}
