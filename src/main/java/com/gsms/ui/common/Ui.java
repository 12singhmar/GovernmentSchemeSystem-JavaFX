package com.gsms.ui.common;

import com.gsms.model.ApplicationStatus;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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

import java.util.function.Function;

/** Small builders so every screen looks the same without repeating layout code. */
public final class Ui {

    private Ui() {
    }

    /** Text column whose value comes from a getter, e.g. col("Name", Citizen::getFullName, 180). */
    public static <T> TableColumn<T, String> col(String title, Function<T, Object> getter, double width) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cell -> {
            Object v = getter.apply(cell.getValue());
            return new ReadOnlyObjectWrapper<>(v == null ? "" : v.toString());
        });
        c.setPrefWidth(width);
        return c;
    }

    /** Numeric column that sorts as a number, shown with the given formatter. */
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

    /** Status column coloured by lifecycle stage. */
    public static <T> TableColumn<T, ApplicationStatus> statusCol(Function<T, ApplicationStatus> getter) {
        TableColumn<T, ApplicationStatus> c = new TableColumn<>("Status");
        c.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        c.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(ApplicationStatus item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeIf(s -> s.startsWith("status-"));
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.label());
                    getStyleClass().add("status-" + item.name());
                }
            }
        });
        c.setPrefWidth(110);
        return c;
    }

    public static <T> TableView<T> table(String emptyMessage) {
        TableView<T> t = new TableView<>();
        t.setPlaceholder(new Label(emptyMessage));
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setMinHeight(170);   // on long pages the scroll pane would otherwise squash the table to its header
        VBox.setVgrow(t, Priority.ALWAYS);
        return t;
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

    /** Page container: title, optional subtitle, then the given content. */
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

    public static VBox statCard(String label, String value) {
        Label number = new Label(value);
        number.getStyleClass().add("stat-number");
        Label caption = new Label(label);
        caption.getStyleClass().add("stat-label");
        VBox card = card(number, caption);
        card.setMinWidth(150);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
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

    /** Two-column label/control form. */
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

    /** Appends a row to a form() grid. */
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

    /** Four-column form (two label/field pairs per row) for wide screens. */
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

    /** Adds label/control at (row, pair) where pair is 0 or 1. */
    public static void put(GridPane grid, int row, int pair, String label, Node control) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        grid.add(l, pair * 2, row);
        grid.add(control, pair * 2 + 1, row);
        if (control instanceof Region) {
            ((Region) control).setMaxWidth(Double.MAX_VALUE);
        }
    }

    public static String orDash(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
