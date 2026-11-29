package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.Department;
import com.gsms.model.Scheme;
import com.gsms.service.ApplicationService;
import com.gsms.service.SchemeService;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Set;

/** All schemes in a searchable, filterable TableView. Double-click opens details and eligibility. */
public class BrowseSchemesScreen {

    private final DashboardShell shell;
    private final SchemeService schemes = new SchemeService();
    private final ApplicationService apps = new ApplicationService();

    private FilteredList<Scheme> filtered;
    private Set<Integer> appliedIds;
    private TableView<Scheme> table;
    private TextField search;
    private ComboBox<String> type;
    private ComboBox<Object> department;
    private CheckBox openOnly;

    public BrowseSchemesScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        appliedIds = apps.mySchemeIds();
        ObservableList<Scheme> all = FXCollections.observableArrayList(schemes.allSchemes());
        all.sort(Comparator.comparing(Scheme::getName));
        filtered = new FilteredList<>(all, s -> true);

        search = Ui.field("Search by name, code or description");
        search.setPrefWidth(280);
        type = new ComboBox<>(FXCollections.observableArrayList("All types", "MAJOR", "MINOR"));
        type.setValue("All types");
        department = new ComboBox<>();
        department.getItems().add("All departments");
        department.getItems().addAll(schemes.departments());
        department.setValue("All departments");
        openOnly = new CheckBox("Open for applications only");
        openOnly.setSelected(true);

        search.textProperty().addListener((o, a, b) -> applyFilter());
        type.setOnAction(e -> applyFilter());
        department.setOnAction(e -> applyFilter());
        openOnly.setOnAction(e -> applyFilter());

        table = Ui.table("No schemes match the filters.");
        table.getColumns().add(Ui.col("Code", Scheme::getCode, 90));
        table.getColumns().add(Ui.col("Scheme", Scheme::getName, 220));
        table.getColumns().add(Ui.col("Category", Scheme::getCategory, 150));
        table.getColumns().add(Ui.col("Department", Scheme::getDepartmentName, 200));
        table.getColumns().add(Ui.col("Type", Scheme::getSchemeType, 70));
        table.getColumns().add(Ui.col("Benefit", s -> Fmt.money(s.getBaseBenefitAmount()) + " - " + Fmt.money(s.getMaxBenefitAmount()), 170));
        table.getColumns().add(Ui.col("Status", Scheme::getStatusText, 90));
        table.getColumns().add(Ui.col("Your status", s -> appliedIds.contains(s.getId()) ? "Applied" : "", 90));
        table.setItems(filtered);
        table.setRowFactory(t -> {
            TableRow<Scheme> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    openDetails(row.getItem());
                }
            });
            return row;
        });

        Button details = Ui.button("View details & check eligibility", "primary");
        details.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        details.setOnAction(e -> openDetails(table.getSelectionModel().getSelectedItem()));

        applyFilter();
        return Ui.page("Browse Schemes", "Select a scheme to check eligibility.",
                Ui.row(search, type, department, openOnly), table, Ui.row(details));
    }

    private void applyFilter() {
        String text = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        LocalDate today = LocalDate.now();
        filtered.setPredicate(s -> {
            if (openOnly.isSelected() && !s.isOpenOn(today)) {
                return false;
            }
            if (!"All types".equals(type.getValue()) && !type.getValue().equals(s.getSchemeType())) {
                return false;
            }
            if (department.getValue() instanceof Department
                    && ((Department) department.getValue()).getId() != s.getDepartmentId()) {
                return false;
            }
            return text.isEmpty() || s.getName().toLowerCase().contains(text)
                    || s.getCode().toLowerCase().contains(text)
                    || (s.getDescription() != null && s.getDescription().toLowerCase().contains(text));
        });
    }

    private void openDetails(Scheme s) {
        try {
            new SchemeDetailsWindow(s, () -> shell.open("My Applications")).show();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
