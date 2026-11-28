package com.gsms.ui.officer;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.service.ApplicationService;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.TreeSet;

/** Applications waiting for a decision, most vulnerable applicants first. */
public class PendingApplicationsScreen {

    private final DashboardShell shell;
    private TableView<Application> table;

    public PendingApplicationsScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        List<Application> pending = new ApplicationService().pendingForMyDepartment();
        ObservableList<Application> items = FXCollections.observableArrayList(pending);
        FilteredList<Application> filtered = new FilteredList<>(items, a -> true);

        TreeSet<String> schemeNames = new TreeSet<>();
        for (Application a : pending) {
            schemeNames.add(a.getSchemeName());
        }
        ComboBox<String> scheme = new ComboBox<>();
        scheme.getItems().add("All schemes");
        scheme.getItems().addAll(schemeNames);
        scheme.setValue("All schemes");
        TextField search = Ui.field("Search applicant name or #id");
        search.setPrefWidth(240);
        Runnable filter = () -> {
            String t = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            filtered.setPredicate(a -> ("All schemes".equals(scheme.getValue()) || a.getSchemeName().equals(scheme.getValue()))
                    && (t.isEmpty() || a.getCitizenName().toLowerCase().contains(t) || String.valueOf(a.getId()).equals(t)));
        };
        scheme.setOnAction(e -> filter.run());
        search.textProperty().addListener((o, a, b) -> filter.run());

        table = Ui.table("Nothing is waiting for review.");
        table.getColumns().add(Ui.col("#", Application::getId, 50));
        table.getColumns().add(Ui.col("Priority", a -> (int) a.getPriorityScore(), 70));
        table.getColumns().add(Ui.col("Applicant", Application::getCitizenName, 190));
        table.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 220));
        table.getColumns().add(Ui.col("Applied on", a -> Fmt.date(a.getApplyDate()), 100));
        table.getColumns().add(Ui.statusCol(Application::getStatus));
        table.getColumns().add(Ui.col("Reviewing officer", Application::getOfficerName, 160));
        table.setItems(filtered);
        table.setRowFactory(t -> {
            TableRow<Application> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    openReview(row.getItem());
                }
            });
            return row;
        });

        Button review = Ui.button("Review selected", "primary");
        review.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        review.setOnAction(e -> openReview(table.getSelectionModel().getSelectedItem()));

        return Ui.page("Pending Applications",
                pending.size() + " application(s) waiting. Sorted by priority score (low income, SC/ST/OBC, rural and senior applicants first).",
                Ui.row(search, scheme), table, Ui.row(review));
    }

    private void openReview(Application a) {
        try {
            new ReviewWindow(a.getId(), shell::refresh).show();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
