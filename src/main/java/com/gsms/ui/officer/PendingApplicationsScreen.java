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
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.TreeSet;

// Applications waiting for a decision, most vulnerable applicants first.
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
        TextField search = Ui.field("Applicant name or reference");
        search.setPrefWidth(240);
        Runnable filter = () -> {
            String t = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            filtered.setPredicate(a -> ("All schemes".equals(scheme.getValue()) || a.getSchemeName().equals(scheme.getValue()))
                    && (t.isEmpty() || a.getCitizenName().toLowerCase().contains(t) || a.getReferenceNo().toLowerCase().contains(t)));
        };
        scheme.setOnAction(e -> filter.run());
        search.textProperty().addListener((o, a, b) -> filter.run());

        table = Ui.table("Nothing is waiting for review.");
        table.getColumns().add(Ui.col("Reference", Application::getReferenceNo, 155));
        table.getColumns().add(Ui.col("Priority", a -> (int) a.getPriorityScore(), 70));
        table.getColumns().add(Ui.col("Applicant", Application::getCitizenName, 190));
        table.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 220));
        table.getColumns().add(Ui.col("Applied on", a -> Fmt.date(a.getApplyDate()), 100));
        table.getColumns().add(Ui.statusCol(Application::getStatus));
        table.getColumns().add(Ui.col("Reviewing officer", Application::getOfficerName, 150));
        table.getColumns().add(reviewColumn());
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

        return Ui.page("Pending Applications",
                "Highest priority first.",
                Ui.row(search, scheme), table);
    }

    // A Review button in every row.
    private TableColumn<Application, Application> reviewColumn() {
        TableColumn<Application, Application> c = new TableColumn<>("Action");
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        c.setCellFactory(col -> new TableCell<>() {
            private final Button b = new Button("Review");

            {
                b.getStyleClass().addAll("outline", "small");
                b.setOnAction(e -> openReview(getItem()));
            }

            @Override
            protected void updateItem(Application a, boolean empty) {
                super.updateItem(a, empty);
                setGraphic(empty || a == null ? null : b);
            }
        });
        c.setPrefWidth(90);
        return c;
    }

    private void openReview(Application a) {
        try {
            new ReviewWindow(a.getId(), shell::refresh).show();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
