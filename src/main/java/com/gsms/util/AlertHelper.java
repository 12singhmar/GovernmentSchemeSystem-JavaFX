package com.gsms.util;

import com.gsms.exception.DataAccessException;
import com.gsms.exception.DuplicateApplicationException;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InsufficientFundException;
import com.gsms.exception.InvalidLoginException;
import com.gsms.exception.NotEligibleException;
import com.gsms.exception.ValidationException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Window;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Every message box in the app goes through here, so wording and look stay consistent. */
public final class AlertHelper {

    private static final Logger LOG = LoggerUtil.getLogger(AlertHelper.class);

    /** Screenshot tour hook: when set, alerts are shown without blocking and handed to it. */
    private static Consumer<Alert> nonBlockingObserver;

    private AlertHelper() {
    }

    public static void setNonBlockingObserver(Consumer<Alert> observer) {
        nonBlockingObserver = observer;
    }

    public static void info(String header, String message) {
        show(Alert.AlertType.INFORMATION, "Done", header, message);
    }

    public static void warning(String header, String message) {
        show(Alert.AlertType.WARNING, "Check this", header, message);
    }

    public static void error(String header, String message) {
        show(Alert.AlertType.ERROR, "Something went wrong", header, message);
    }

    /** Picks a header and a readable body for each exception type. */
    public static void showError(GsmsException e) {
        if (e instanceof ValidationException) {
            show(Alert.AlertType.WARNING, "Please fix the form", "Please fix the following:",
                    bullets(((ValidationException) e).getErrors()));
        } else if (e instanceof NotEligibleException) {
            show(Alert.AlertType.WARNING, "Not eligible", "You do not meet this scheme's rules:",
                    bullets(((NotEligibleException) e).getReasons()));
        } else if (e instanceof DuplicateApplicationException) {
            show(Alert.AlertType.WARNING, "Already applied", "Duplicate application", e.getMessage());
        } else if (e instanceof InsufficientFundException) {
            show(Alert.AlertType.ERROR, "Insufficient funds", "The fund pool cannot cover this payment",
                    e.getMessage() + "\n\nNothing was changed. Ask the administrator to increase the budget.");
        } else if (e instanceof InvalidLoginException) {
            show(Alert.AlertType.ERROR, "Login failed", "Could not log in", e.getMessage());
        } else if (e instanceof DataAccessException) {
            LOG.log(Level.WARNING, "Database error shown to user", e);
            show(Alert.AlertType.ERROR, "Database error", "The operation was cancelled and rolled back",
                    e.getMessage());
        } else {
            show(Alert.AlertType.WARNING, "Not allowed", "This action cannot be completed", e.getMessage());
        }
    }

    public static boolean confirm(String header, String message) {
        Alert alert = build(Alert.AlertType.CONFIRMATION, "Please confirm", header, message);
        if (nonBlockingObserver != null) {
            alert.show();
            nonBlockingObserver.accept(alert);
            return false;
        }
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.OK;
    }

    private static String bullets(List<String> lines) {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append("•  ").append(line).append('\n');
        }
        return sb.toString().trim();
    }

    private static Alert build(Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        Label body = new Label(message);
        body.setWrapText(true);
        body.setMaxWidth(460);
        alert.getDialogPane().setContent(body);
        alert.getDialogPane().setMinWidth(480);
        Window owner = Navigator.getStage();
        if (owner != null && owner.isShowing()) {
            alert.initOwner(owner);
        }
        return alert;
    }

    private static void show(Alert.AlertType type, String title, String header, String message) {
        Alert alert = build(type, title, header, message);
        if (nonBlockingObserver != null) {
            alert.show();
            nonBlockingObserver.accept(alert);
        } else {
            alert.showAndWait();
        }
    }
}
