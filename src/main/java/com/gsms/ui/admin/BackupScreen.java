package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Scheme;
import com.gsms.service.BackupService;
import com.gsms.service.ReportService;
import com.gsms.service.ReportTable;
import com.gsms.service.SchemeBackup;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.File;
import java.time.LocalDate;

/** One-click export of every report, and serialization backup / restore of scheme configuration. */
public class BackupScreen {

    private final BackupService backups = new BackupService();
    private final ReportService reports = new ReportService();
    private final ListView<File> files = new ListView<>();
    private final TableView<Scheme> preview = Ui.table("Select a backup to see what it contains.");
    private final Label info = Ui.muted("");
    private SchemeBackup selected;

    public Node build() {
        Button exportAll = Ui.button("Export all reports (CSV)", "primary");
        exportAll.setOnAction(e -> exportAll());
        Button backup = Ui.button("Back up schemes now", "primary");
        backup.setOnAction(e -> backup());
        Button restore = Ui.button("Restore selected backup", "danger");
        restore.setOnAction(e -> restore());

        files.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(File f, boolean empty) {
                super.updateItem(f, empty);
                setText(empty || f == null ? null : f.getName() + "   (" + (f.length() / 1024 + 1) + " KB)");
            }
        });
        files.setPrefWidth(330);
        files.setPlaceholder(new Label("No backups yet."));
        files.getSelectionModel().selectedItemProperty().addListener((o, a, f) -> showBackup(f));

        preview.getColumns().add(Ui.col("Code", Scheme::getCode, 90));
        preview.getColumns().add(Ui.col("Scheme", Scheme::getName, 200));
        preview.getColumns().add(Ui.col("Active", s -> s.isActive() ? "Yes" : "No", 60));
        preview.getColumns().add(Ui.col("Budget", s -> s.getFundPool() == null ? "-" : Fmt.money(s.getFundPool().getTotalBudget()), 160));
        preview.getColumns().add(Ui.col("Rules", s -> s.getRule() == null ? "-" : s.getRule().describe(), 260));
        reloadFiles();

        VBox right = new VBox(8, info, preview);
        HBox.setHgrow(right, Priority.ALWAYS);
        return Ui.page("Export & Backup",
                "Backups serialize every scheme with its rules and budget. Restoring never touches applications or payments.",
                Ui.card(Ui.sectionTitle("Export"), Ui.row(exportAll, Ui.muted("Writes one CSV per report into exports/"))),
                Ui.card(Ui.sectionTitle("Scheme backups"), Ui.row(backup, restore), new HBox(12, files, right)));
    }

    private void reloadFiles() {
        files.setItems(FXCollections.observableArrayList(backups.listBackups()));
    }

    private void showBackup(File f) {
        if (f == null) {
            preview.getItems().clear();
            info.setText("");
            selected = null;
            return;
        }
        try {
            selected = backups.read(f);
            info.setText("Created " + selected.getCreatedAt() + " by " + selected.getCreatedBy() + "  •  "
                    + selected.getSchemes().size() + " schemes");
            preview.setItems(FXCollections.observableArrayList(selected.getSchemes()));
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void exportAll() {
        File folder = new File("exports");
        int n = 0;
        try {
            for (String name : reports.reportNames()) {
                ReportTable t = reports.run(name);
                reports.export(t, new File(folder, name.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + LocalDate.now() + ".csv"));
                n++;
            }
            AlertHelper.info("Reports exported", n + " CSV files written to\n" + folder.getAbsolutePath());
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    public void backup() {
        try {
            File f = backups.backupSchemes();
            reloadFiles();
            files.getSelectionModel().select(f);
            AlertHelper.info("Backup saved", "Scheme configuration saved to\n" + f.getAbsolutePath());
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void restore() {
        if (selected == null) {
            AlertHelper.warning("Select a backup", "Choose a backup file from the list first.");
            return;
        }
        if (!AlertHelper.confirm("Restore backup from " + selected.getCreatedAt() + "?",
                "Scheme details, rules and budgets are replaced with the backed-up values. Applications and payments are kept.")) {
            return;
        }
        try {
            int n = backups.restore(selected);
            AlertHelper.info("Restored", n + " schemes restored.");
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    public ListView<File> getFiles() {
        return files;
    }
}
