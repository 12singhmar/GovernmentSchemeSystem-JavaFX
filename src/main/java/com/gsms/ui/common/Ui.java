package com.gsms.ui.common;

import com.gsms.model.ApplicationStatus;
import com.gsms.model.AuditEntry;
import com.gsms.model.EligibilityResult;
import com.gsms.model.Scheme;
import com.gsms.util.Fmt;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// Small builders so every screen looks the same without repeating layout code.
public final class Ui {

    private Ui() {
    }

    // Text column whose value comes from a getter, e.g. col("Name", Citizen::getFullName, 180).
    public static <T> TableColumn<T, String> col(String title, Function<T, Object> getter, double width) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cell -> {
            Object v = getter.apply(cell.getValue());
            return new ReadOnlyObjectWrapper<>(v == null ? "" : v.toString());
        });
        c.setPrefWidth(width);
        return c;
    }

    // Numeric column that sorts as a number, shown with the given formatter.
    public static <T> TableColumn<T, Double> numberCol(String title, Function<T, Double> getter,
                                                       Function<Double, String> format, double width) {
        TableColumn<T, Double> c = new TableColumn<>(title);
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        c.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : format.apply(item));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        c.setPrefWidth(width);
        return c;
    }

    // Status column: each cell shows a small coloured status label.
    public static <T> TableColumn<T, ApplicationStatus> statusCol(Function<T, ApplicationStatus> getter) {
        TableColumn<T, ApplicationStatus> c = new TableColumn<>("Status");
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        c.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(ApplicationStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : statusLabel(item));
            }
        });
        c.setPrefWidth(115);
        return c;
    }

    // "Under review" with the colours of that stage (see .status-* in app.css).
    public static Label statusLabel(ApplicationStatus status) {
        Label l = new Label(status.label());
        l.getStyleClass().addAll("status", "status-" + status.name());
        return l;
    }

    public static <T> TableView<T> table(String emptyMessage) {
        TableView<T> t = new TableView<>();
        t.setPlaceholder(new Label(emptyMessage));
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setMinHeight(170);   // on long pages the scroll pane would otherwise squash the table to its header
        VBox.setVgrow(t, Priority.ALWAYS);
        return t;
    }

    // For short lists: size the table to its rows instead of stretching it down the page.
    public static void fitRows(TableView<?> t, int rows) {
        double h = 36 + Math.max(rows, 2) * 27;
        t.setMinHeight(h);
        t.setPrefHeight(h);
        t.setMaxHeight(h);
        VBox.setVgrow(t, Priority.NEVER);
    }

    public static Label pageTitle(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("page-title");
        return l;
    }

    public static Label sectionTitle(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        return l;
    }

    public static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        l.setWrapText(true);
        return l;
    }

    // Page container: title, optional subtitle, then the given content.
    public static VBox page(String title, String subtitle, Node... content) {
        VBox box = new VBox(12);
        box.getStyleClass().add("content");
        box.getChildren().add(pageTitle(title));
        if (subtitle != null) {
            box.getChildren().add(muted(subtitle));
        }
        box.getChildren().addAll(content);
        return box;
    }

    public static VBox card(Node... content) {
        VBox box = new VBox(8, content);
        box.getStyleClass().add("card");
        return box;
    }

    public static HBox row(Node... nodes) {
        HBox box = new HBox(8, nodes);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static Button button(String text, String styleClass) {
        Button b = new Button(text);
        if (styleClass != null) {
            b.getStyleClass().add(styleClass);
        }
        return b;
    }

    public static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        return f;
    }

    // Two-column label/control form.
    public static GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.setPadding(new Insets(4));
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(130);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setFillWidth(true);
        g.getColumnConstraints().addAll(labels, fields);
        return g;
    }

    // Appends a row to a form() grid.
    public static void addRow(GridPane grid, String label, Node control) {
        int row = grid.getRowCount();
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        grid.add(l, 0, row);
        grid.add(control, 1, row);
        if (control instanceof Region) {
            ((Region) control).setMaxWidth(Double.MAX_VALUE);
        }
    }

    // Four-column form (two label/field pairs per row) for wide screens.
    public static GridPane wideForm() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints labels = new ColumnConstraints();
            labels.setMinWidth(120);
            ColumnConstraints fields = new ColumnConstraints();
            fields.setHgrow(Priority.ALWAYS);
            fields.setPrefWidth(200);
            g.getColumnConstraints().addAll(labels, fields);
        }
        return g;
    }

    // Adds label/control at (row, pair) where pair is 0 or 1.
    public static void put(GridPane grid, int row, int pair, String label, Node control) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        grid.add(l, pair * 2, row);
        grid.add(control, pair * 2 + 1, row);
        if (control instanceof Region) {
            ((Region) control).setMaxWidth(Double.MAX_VALUE);
        }
    }

    // Header with the SchemeSeva name. Anything passed in (search, user, logout) goes on the right.
    public static HBox masthead(Node... right) {
        Label scheme = new Label("Scheme");
        scheme.getStyleClass().add("wordmark");
        Label seva = new Label("Seva");
        seva.getStyleClass().add("wordmark-accent");
        Label sub = new Label("Government Scheme\nManagement System");
        sub.getStyleClass().add("masthead-sub");
        HBox bar = new HBox(new HBox(scheme, seva), sub, spacer());
        bar.getChildren().addAll(right);
        bar.getStyleClass().add("masthead");
        return bar;
    }

    // Summary card with a coloured top edge: accent is "", "green", "amber" or "red".
    public static VBox stat(String label, String value, String accent) {
        Label v = new Label(value);
        v.getStyleClass().add("stat-value");
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        VBox box = new VBox(v, l);
        box.getStyleClass().add("stat");
        if (!accent.isEmpty()) {
            box.getStyleClass().add("stat-" + accent);
        }
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    public static HBox stats(VBox... cards) {
        return new HBox(10, cards);
    }

    // Rounded label in the colours of .status-KEY, e.g. pill("Eligible", "ELIGIBLE").
    public static Label pill(String text, String key) {
        Label l = new Label(text);
        l.getStyleClass().addAll("status", "status-" + key);
        return l;
    }

    // Small rounded green tag such as "Housing" or "Rural".
    public static Label tag(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("tag");
        return l;
    }

    // One row per scheme: name, a ProgressBar of how much of its budget is used, and the percentage.
    public static VBox fundBars(List<Scheme> schemes) {
        VBox rows = new VBox(8);
        for (Scheme s : schemes) {
            double used = s.getFundPool().getUtilisationPercent() / 100.0;
            Label name = new Label(s.getName());
            name.getStyleClass().add("bar-name");
            ProgressBar bar = new ProgressBar(used);
            bar.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(bar, Priority.ALWAYS);
            if (used > 0.6) {
                bar.getStyleClass().add("high");          // amber: the scheme is running out of money
            }
            Label pct = new Label(Fmt.percent(s.getFundPool().getUtilisationPercent()));
            pct.getStyleClass().add("bar-value");
            HBox row = new HBox(10, name, bar, pct);
            row.setAlignment(Pos.CENTER_LEFT);
            rows.getChildren().add(row);
        }
        return rows;
    }

    // Progress tracker: each stage shows the date and who did it, taken from the audit history.
    public static HBox tracker(ApplicationStatus current, List<AuditEntry> history) {
        Map<String, AuditEntry> reached = new HashMap<>();
        for (AuditEntry e : history) {
            reached.putIfAbsent(e.getNewStatus(), e);
        }
        List<ApplicationStatus> steps = new ArrayList<>();
        steps.add(ApplicationStatus.SUBMITTED);
        steps.add(ApplicationStatus.UNDER_REVIEW);
        if (current == ApplicationStatus.REJECTED) {
            steps.add(ApplicationStatus.REJECTED);
        } else {
            steps.add(ApplicationStatus.APPROVED);
            steps.add(ApplicationStatus.DISBURSED);
        }
        HBox box = new HBox();
        box.getStyleClass().add("tracker");
        for (ApplicationStatus step : steps) {
            AuditEntry e = reached.get(step.name());
            Label title = new Label(step.label());
            title.getStyleClass().add("step-title");
            Label meta = new Label(e == null ? "Pending" : stepDate(e) + ", " + e.getChangedBy());
            meta.getStyleClass().add("step-meta");
            VBox v = new VBox(title, meta);
            v.getStyleClass().add("step");
            if (e == null) {
                v.getStyleClass().add("step-todo");
            } else if (step == ApplicationStatus.REJECTED) {
                v.getStyleClass().add("step-rejected");
            } else if (step == current && step != ApplicationStatus.DISBURSED) {
                v.getStyleClass().add("step-current");     // reached, waiting for the next step
            } else {
                v.getStyleClass().add("step-done");
            }
            HBox.setHgrow(v, Priority.ALWAYS);
            v.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(v);
        }
        return box;
    }

    private static String stepDate(AuditEntry e) {
        String d = e.getChangeDate();
        return d == null || d.length() < 10 ? "" : Fmt.date(LocalDate.parse(d.substring(0, 10)));
    }

    // Eligibility check as a table: Rule | Required | You have | Result.
    public static GridPane ruleTable(EligibilityResult result) {
        GridPane g = new GridPane();
        g.getStyleClass().add("rule-grid");
        String[] heads = {"Rule", "Required", "Applicant", "Result"};
        for (int i = 0; i < heads.length; i++) {
            Label h = new Label(heads[i]);
            h.getStyleClass().add("rule-head");
            h.setMaxWidth(Double.MAX_VALUE);
            g.add(h, i, 0);
        }
        int row = 1;
        for (EligibilityResult.RuleCheck c : result.getChecks()) {
            Label verdict = new Label(c.isMet() ? "Met" : "Not met");
            verdict.getStyleClass().add(c.isMet() ? "ok" : "bad");
            Label[] cells = {new Label(c.getRule()), new Label(c.getRequired()), new Label(c.getActual()), verdict};
            for (int i = 0; i < cells.length; i++) {
                cells[i].getStyleClass().add("rule-cell");
                cells[i].setMaxWidth(Double.MAX_VALUE);
                g.add(cells[i], i, row);
            }
            row++;
        }
        double[] widths = {26, 34, 26, 14};
        for (double w : widths) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(w);
            g.getColumnConstraints().add(c);
        }
        return g;
    }

    // Green or red box under the rule table with the overall result.
    public static Label verdict(boolean eligible, String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        l.getStyleClass().addAll(eligible ? "verdict-yes" : "verdict-no", eligible ? "ok" : "bad");
        return l;
    }

    public static String orDash(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
