package com.gsms;

import com.gsms.exception.DataAccessException;
import com.gsms.util.DatabaseInitializer;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Navigator;
import com.gsms.util.Session;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JavaFX entry point. Lifecycle: init() prepares the database (no UI allowed there),
 * start() opens the login screen, stop() logs the shutdown.
 */
public class Main extends Application {

    private static final Logger LOG = LoggerUtil.getLogger(Main.class);
    private String startupError;

    @Override
    public void init() {
        LOG.info("GSMS starting");
        try {
            DatabaseInitializer.ensureDatabase();
        } catch (DataAccessException e) {
            LOG.log(Level.SEVERE, "Database initialisation failed", e);
            startupError = e.getMessage();
        }
    }

    @Override
    public void start(Stage stage) {
        if (startupError != null) {
            Alert alert = new Alert(Alert.AlertType.ERROR, startupError);
            alert.setHeaderText("Could not open the database");
            alert.showAndWait();
            Platform.exit();
            return;
        }
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> LOG.log(Level.SEVERE, "Unexpected error", e));
        Navigator.init(stage);
        Navigator.showLogin();
        stage.show();
        LOG.info("Login screen shown");
    }

    @Override
    public void stop() {
        if (Session.isLoggedIn()) {
            LOG.info("Closing while " + Session.getUsername() + " was logged in");
        }
        LOG.info("GSMS stopped");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
