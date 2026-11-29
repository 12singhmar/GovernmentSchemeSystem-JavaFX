package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.AuditEntry;
import com.gsms.service.AdminService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/** Every application status change: who, what, when. */
public class AuditLogScreen {

    private final AdminService admin = new AdminService();

    public Node build() throws GsmsException {
        TextField filter = Ui.field("Filter by user, status, or application #");
        filter.setPrefWidth(300);
        Label count = Ui.muted("");
        TableView<AuditEntry> table = Ui.table("No audit entries.");
        table.getColumns().add(Ui.col("When", AuditEntry::getChangeDate, 150));
        table.getColumns().add(Ui.col("Application", e -> Application.referenceFor(
                Integer.parseInt(e.getChangeDate().substring(0, 4)), e.getApplicationId()), 155));
        table.getColumns().add(Ui.col("From", e -> e.getOldStatus() == null ? "New" : label(e.getOldStatus()), 110));
        table.getColumns().add(Ui.col("To", e -> label(e.getNewStatus()), 110));
        table.getColumns().add(Ui.col("By", AuditEntry::getChangedBy, 100));
        table.getColumns().add(Ui.col("Note", AuditEntry::getNote, 300));

        Runnable load = () -> {
            try {
                List<AuditEntry> rows = admin.auditLog(filter.getText());
                table.setItems(FXCollections.observableArrayList(rows));
                count.setText(rows.size() + " entries (newest first, up to 1000)");
            } catch (GsmsException e) {
                AlertHelper.showError(e);
            }
        };
        Button go = Ui.button("Filter", "primary");
        go.setDefaultButton(true);
        go.setOnAction(e -> load.run());
        load.run();
        return Ui.page("Audit Log", null,
                Ui.row(filter, go, count), table);
    }

    private static String label(String status) {
        try {
            return ApplicationStatus.valueOf(status).label();
        } catch (IllegalArgumentException e) {
            return status;
        }
    }
}
