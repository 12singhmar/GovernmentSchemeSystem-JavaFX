package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Department;
import com.gsms.service.AdminService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Validator;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class DepartmentsScreen {

    private final AdminService admin = new AdminService();
    private TableView<Department> table;
    private final TextField name = Ui.field("Ministry of ...");
    private final TextField code = Ui.field("Up to 10 characters");
    private final TextField ministry = Ui.field("Short ministry name");
    private final TextField head = Ui.field("Head of department");
    private final TextField year = Ui.field("e.g. 1985");
    private Department editing;

    public Node build() throws GsmsException {
        table = Ui.table("No departments.");
        table.getColumns().add(Ui.col("Code", Department::getCode, 70));
        table.getColumns().add(Ui.col("Department", Department::getName, 280));
        table.getColumns().add(Ui.col("Ministry", Department::getMinistry, 130));
        table.getColumns().add(Ui.col("Head", Department::getHeadName, 160));
        table.getColumns().add(Ui.col("Est.", Department::getEstablishedYear, 60));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, d) -> load(d));
        reload();

        GridPane form = Ui.form();
        Ui.addRow(form, "Name *", name);
        Ui.addRow(form, "Code *", code);
        Ui.addRow(form, "Ministry *", ministry);
        Ui.addRow(form, "Head", head);
        Ui.addRow(form, "Established", year);
        Button newBtn = new Button("New");
        newBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            load(null);
        });
        Button save = Ui.button("Save", "primary");
        save.setOnAction(e -> save());
        Button delete = Ui.button("Delete", "danger");
        delete.setOnAction(e -> delete());

        VBox editor = Ui.card(Ui.sectionTitle("Department details"), form, Ui.row(newBtn, save, delete));
        editor.setPrefWidth(380);
        HBox body = new HBox(14, table, editor);
        HBox.setHgrow(table, Priority.ALWAYS);
        return Ui.page("Departments", "Departments own schemes; officers review applications for their department's schemes.", body);
    }

    private void reload() throws GsmsException {
        table.setItems(FXCollections.observableArrayList(admin.departments()));
    }

    private void load(Department d) {
        editing = d;
        name.setText(d == null ? "" : d.getName());
        code.setText(d == null ? "" : d.getCode());
        ministry.setText(d == null ? "" : d.getMinistry());
        head.setText(d == null ? "" : d.getHeadName());
        year.setText(d == null || d.getEstablishedYear() == null ? "" : String.valueOf(d.getEstablishedYear()));
    }

    private void save() {
        Department d = new Department();
        d.setId(editing == null ? 0 : editing.getId());
        d.setName(name.getText().trim());
        d.setCode(code.getText().trim().toUpperCase());
        d.setMinistry(ministry.getText().trim());
        d.setHeadName(head.getText().trim());
        Validator v = new Validator();
        d.setEstablishedYear(Validator.isBlank(year.getText()) ? null : v.parseInt("Established year", year.getText(), 0));
        try {
            v.throwIfInvalid();
            admin.saveDepartment(d);
            reload();
            AlertHelper.info("Saved", d.getName() + " has been saved.");
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void delete() {
        if (editing == null) {
            AlertHelper.warning("Select a department", "Choose the department to delete first.");
            return;
        }
        if (!AlertHelper.confirm("Delete " + editing.getName() + "?", "This cannot be undone.")) {
            return;
        }
        try {
            admin.deleteDepartment(editing.getId());
            reload();
            load(null);
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
