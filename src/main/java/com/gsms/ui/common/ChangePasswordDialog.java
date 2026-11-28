package com.gsms.ui.common;

import com.gsms.exception.GsmsException;
import com.gsms.service.AuthService;
import com.gsms.util.AlertHelper;
import com.gsms.util.Navigator;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.GridPane;

public final class ChangePasswordDialog {

    private ChangePasswordDialog() {
    }

    public static void show() {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Change password");
        d.setHeaderText("Choose a new password (at least 6 characters)");
        if (Navigator.getStage() != null) {
            d.initOwner(Navigator.getStage());
        }
        PasswordField current = new PasswordField();
        PasswordField next = new PasswordField();
        PasswordField confirm = new PasswordField();
        GridPane form = Ui.form();
        Ui.addRow(form, "Current password", current);
        Ui.addRow(form, "New password", next);
        Ui.addRow(form, "Confirm new password", confirm);
        d.getDialogPane().setContent(form);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.showAndWait().ifPresent(b -> {
            if (b == ButtonType.OK) {
                try {
                    new AuthService().changePassword(current.getText(), next.getText(), confirm.getText());
                    AlertHelper.info("Password changed", "Use the new password next time you log in.");
                } catch (GsmsException e) {
                    AlertHelper.showError(e);
                }
            }
        });
    }
}
