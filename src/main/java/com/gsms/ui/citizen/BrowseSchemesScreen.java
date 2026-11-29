package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.EligibilityRule;
import com.gsms.model.Scheme;
import com.gsms.service.ApplicationService;
import com.gsms.service.SchemeService;
import com.gsms.ui.common.DashboardShell;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// All open schemes, with the citizen's own status for each: Eligible, Applied or Not eligible.
public class BrowseSchemesScreen {

    // What the logged-in citizen's relationship to a scheme is. Also the CSS key of its pill.
    enum MyStatus {
        ELIGIBLE("Eligible"), APPLIED("Applied"), NOT_ELIGIBLE("Not eligible");

        final String text;

        MyStatus(String text) {
            this.text = text;
        }
    }

    private final DashboardShell shell;
    private final SchemeService schemes = new SchemeService();
    private final ApplicationService apps = new ApplicationService();

    private final Map<Integer, MyStatus> status = new HashMap<>();
    private FilteredList<Scheme> filtered;
    private TextField search;
    private ComboBox<String> category;
    private final ToggleGroup tabs = new ToggleGroup();

    public BrowseSchemesScreen(DashboardShell shell) {
        this.shell = shell;
    }

    public Node build() throws GsmsException {
        LocalDate today = LocalDate.now();
        List<Scheme> open = new ArrayList<>();
        for (Scheme s : schemes.allSchemes()) {
            if (s.isOpenOn(today)) {
                open.add(s);
            }
        }
        open.sort(Comparator.comparing(Scheme::getName));

        // work out the citizen's status for each scheme once, using the same eligibility check as Apply
        Set<Integer> applied = apps.mySchemeIds();
        TreeSet<String> categories = new TreeSet<>();
        for (Scheme s : open) {
            if (applied.contains(s.getId())) {
                status.put(s.getId(), MyStatus.APPLIED);
            } else if (apps.checkMyEligibility(s.getId()).isEligible()) {
                status.put(s.getId(), MyStatus.ELIGIBLE);
            } else {
                status.put(s.getId(), MyStatus.NOT_ELIGIBLE);
            }
            if (s.getCategory() != null) {
                categories.add(s.getCategory());
            }
        }

        ObservableList<Scheme> all = FXCollections.observableArrayList(open);
        filtered = new FilteredList<>(all, s -> true);

        search = Ui.field("Search");
        search.setPrefWidth(320);
        String fromHeader = shell.takeSearch();
        if (fromHeader != null) {
            search.setText(fromHeader);
        }
        category = new ComboBox<>();
        category.getItems().add("All categories");
        category.getItems().addAll(categories);
        category.setValue("All categories");
        search.textProperty().addListener((o, a, b) -> applyFilter());
        category.setOnAction(e -> applyFilter());

        HBox tabRow = new HBox(tab("All schemes"), tab("Eligible for me"), tab("Applied"));
        tabRow.getStyleClass().add("tab-row");
        tabs.getToggles().get(0).setSelected(true);
        tabs.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) {
                a.setSelected(true);      // keep one tab always selected
            }
            applyFilter();
        });

        Label count = Ui.muted("");
        filtered.addListener((javafx.collections.ListChangeListener<Scheme>) c ->
                count.setText("Total " + filtered.size() + " schemes available"));

        TableView<Scheme> table = Ui.table("No schemes match.");
        table.getColumns().add(nameColumn());
        table.getColumns().add(tagColumn());
        table.getColumns().add(Ui.col("Benefit up to", s -> Fmt.money(s.getMaxBenefitAmount()), 120));
        table.getColumns().add(statusColumn());
        table.setItems(filtered);
        table.setRowFactory(t -> {
            TableRow<Scheme> row = new TableRow<>() {
                @Override
                protected void updateItem(Scheme s, boolean empty) {
                    super.updateItem(s, empty);
                    getStyleClass().remove("eligible-row");
                    if (!empty && s != null && status.get(s.getId()) == MyStatus.ELIGIBLE) {
                        getStyleClass().add("eligible-row");
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    openDetails(row.getItem());
                }
            });
            return row;
        });
        table.setFixedCellSize(46);

        Button details = Ui.button("View details", "primary");
        details.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        details.setOnAction(e -> openDetails(table.getSelectionModel().getSelectedItem()));

        applyFilter();
        count.setText("Total " + filtered.size() + " schemes available");
        return Ui.page("Browse Schemes", null, Ui.row(search, category), tabRow, count, table, Ui.row(details));
    }

    private ToggleButton tab(String text) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().setAll("tab-link");
        b.setToggleGroup(tabs);
        return b;
    }

    // Scheme name in bold with its department underneath.
    private TableColumn<Scheme, Scheme> nameColumn() {
        TableColumn<Scheme, Scheme> c = new TableColumn<>("Scheme");
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Scheme s, boolean empty) {
                super.updateItem(s, empty);
                setText(null);
                if (empty || s == null) {
                    setGraphic(null);
                    return;
                }
                Label name = new Label(s.getName());
                name.setStyle("-fx-font-weight: bold; -fx-text-fill: #111827;");
                Label dept = new Label(s.getDepartmentName());
                dept.getStyleClass().add("ministry");
                setGraphic(new VBox(1, name, dept));
            }
        });
        c.setPrefWidth(300);
        return c;
    }

    private TableColumn<Scheme, Scheme> tagColumn() {
        TableColumn<Scheme, Scheme> c = new TableColumn<>("Category");
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Scheme s, boolean empty) {
                super.updateItem(s, empty);
                setText(null);
                if (empty || s == null) {
                    setGraphic(null);
                    return;
                }
                HBox box = new HBox(4);
                for (String t : tagsFor(s)) {
                    box.getChildren().add(Ui.tag(t));
                }
                setGraphic(box);
            }
        });
        c.setPrefWidth(190);
        return c;
    }

    private TableColumn<Scheme, MyStatus> statusColumn() {
        TableColumn<Scheme, MyStatus> c = new TableColumn<>("Status");
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(status.get(cell.getValue().getId())));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(MyStatus st, boolean empty) {
                super.updateItem(st, empty);
                setText(null);
                setGraphic(empty || st == null ? null : Ui.pill(st.text, st.name()));
            }
        });
        c.setPrefWidth(110);
        return c;
    }

    // Tags come from the data: the department's category, plus Rural/Urban and Women where the rule says so.
    static List<String> tagsFor(Scheme s) {
        List<String> tags = new ArrayList<>();
        if (s.getCategory() != null) {
            tags.add(s.getCategory());
        }
        EligibilityRule r = s.getRule();
        if (r != null) {
            if (!"ALL".equals(r.getLocationType())) {
                tags.add("RURAL".equals(r.getLocationType()) ? "Rural" : "Urban");
            }
            if ("F".equals(r.getGenderRestriction())) {
                tags.add("Women");
            }
        }
        return tags;
    }

    private void applyFilter() {
        String text = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        String tab = ((ToggleButton) tabs.getSelectedToggle()).getText();
        filtered.setPredicate(s -> {
            MyStatus st = status.get(s.getId());
            if (tab.equals("Eligible for me") && st != MyStatus.ELIGIBLE) {
                return false;
            }
            if (tab.equals("Applied") && st != MyStatus.APPLIED) {
                return false;
            }
            if (!"All categories".equals(category.getValue()) && !category.getValue().equals(s.getCategory())) {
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
