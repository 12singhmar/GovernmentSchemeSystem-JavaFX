package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.service.ReportService;
import com.gsms.service.ReportTable;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Navigator;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.util.List;

/** Pick a report, view it in a table, export it as CSV or a text report. */
public class ReportsScreen {

    private final ReportService reports = new ReportService();
    private final TableView<List<String>> table = Ui.table("Choose a report.");
    private ReportTable current;

    public Node build() throws GsmsException {
        ComboBox<String> choice = new ComboBox<>(FXCollections.observableArrayList(reports.reportNames()));
        choice.setValue(reports.reportNames().get(0));
        choice.setOnAction(e -> show(choice.getValue()));
        Button csv = Ui.button("Export CSV", "primary");
        csv.setOnAction(e -> export("csv"));
        Button txt = new Button("Export text report");
        txt.setOnAction(e -> export("txt"));
        show(choice.getValue());
        return Ui.page("Reports", "Scheme-wise, department-wise, fund usage and status counts.",
                Ui.row(choice, Ui.spacer(), csv, txt), table);
    }

    private void show(String name) {
        try {
            current = reports.run(name);
            table.getColumns().clear();
            for (int i = 0; i < current.getHeaders().size(); i++) {
                final int index = i;
                TableColumn<List<String>, String> c = new TableColumn<>(current.getHeaders().get(i));
                c.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().get(index)));
                c.setPrefWidth(i == 1 ? 220 : 110);
                table.getColumns().add(c);
            }
            table.setItems(FXCollections.observableArrayList(current.getRows()));
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void export(String extension) {
        if (current == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + current.getTitle());
        File folder = new File("exports");
        folder.mkdirs();
        chooser.setInitialDirectory(folder.getAbsoluteFile());
        chooser.setInitialFileName(current.getTitle().toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + LocalDate.now() + "." + extension);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(extension.toUpperCase() + " file", "*." + extension));
        File file = chooser.showSaveDialog(Navigator.getStage());
        if (file == null) {
            return;
        }
        try {
            reports.export(current, file);
            AlertHelper.info("Exported", current.getRows().size() + " rows written to\n" + file.getAbsolutePath());
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
