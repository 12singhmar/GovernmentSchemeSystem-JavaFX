package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Department;
import com.gsms.model.Officer;
import com.gsms.service.AdminService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;

/** Create officers (each gets a login named after the employee code), edit, deactivate, reset password. */
public class OfficersScreen {

    private final AdminService admin = new AdminService();
    private TableView<Officer> table;
    private Officer editing;

    private final TextField name = Ui.field("Full name");
    private final TextField code = Ui.field("e.g. EMP031 (also the login)");
    private final ComboBox<Department> department = new ComboBox<>();
    private final TextField designation = Ui.field("Designation");
    private final TextField district = Ui.field("District");
    private final TextField state = Ui.field("State");
    private final TextField phone = Ui.field("10 digits");
    private final DatePicker joined = new DatePicker(LocalDate.now());
    private final CheckBox active = new CheckBox("Active (can log in)");
    private final PasswordField password = new PasswordField();

    public Node build() throws GsmsException {
        department.getItems().addAll(admin.departments());
        password.setPromptText("New officer: initial password / existing: new password to reset");

        table = Ui.table("No officers.");
        table.getColumns().add(Ui.col("Code", Officer::getEmployeeCode, 70));
        table.getColumns().add(Ui.col("Name", Officer::getFullName, 180));
        table.getColumns().add(Ui.col("Department", Officer::getDepartmentName, 230));
        table.getColumns().add(Ui.col("Designation", Officer::getDesignation, 190));
        table.getColumns().add(Ui.col("District", Officer::getAssignedDistrict, 110));
        table.getColumns().add(Ui.col("State", Officer::getAssignedState, 110));
        table.getColumns().add(Ui.col("Active", o -> o.isActive() ? "Yes" : "No", 60));
        table.setPrefHeight(260);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, s) -> load(s));
        reload();

        GridPane form = Ui.wideForm();
        Ui.put(form, 0, 0, "Name *", name);
        Ui.put(form, 0, 1, "Employee code *", code);
        Ui.put(form, 1, 0, "Department *", department);
        Ui.put(form, 1, 1, "Designation", designation);
        Ui.put(form, 2, 0, "District", district);
        Ui.put(form, 2, 1, "State", state);
        Ui.put(form, 3, 0, "Phone", phone);
        Ui.put(form, 3, 1, "Join date *", joined);
        Ui.put(form, 4, 0, "Password", password);
        Ui.put(form, 4, 1, "", active);

        Button newBtn = new Button("New officer");
        newBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            load(null);
        });
        Button save = Ui.button("Save", "primary");
        save.setOnAction(e -> save());
        Button reset = new Button("Reset password");
        reset.setOnAction(e -> resetPassword());

        load(null);
        return Ui.page("Manage Officers", "A new officer's login username is their employee code in lower case.",
                table, Ui.card(Ui.sectionTitle("Officer details"), form, Ui.row(newBtn, save, reset)));
    }

    private void reload() throws GsmsException {
        table.setItems(FXCollections.observableArrayList(admin.officers()));
    }

    private void load(Officer o) {
        editing = o;
        name.setText(o == null ? "" : o.getFullName());
        code.setText(o == null ? "" : o.getEmployeeCode());
        code.setDisable(o != null);   // the code is also the username
        department.setValue(null);
        if (o != null) {
            for (Department d : department.getItems()) {
                if (d.getId() == o.getDepartmentId()) {
                    department.setValue(d);
                }
            }
        }
        designation.setText(o == null ? "" : o.getDesignation());
        district.setText(o == null ? "" : o.getAssignedDistrict());
        state.setText(o == null ? "" : o.getAssignedState());
        phone.setText(o == null ? "" : o.getPhone());
        joined.setValue(o == null ? LocalDate.now() : o.getJoinDate());
        active.setSelected(o == null || o.isActive());
        password.clear();
    }

    private void save() {
        Officer o = new Officer();
        o.setId(editing == null ? 0 : editing.getId());
        o.setFullName(name.getText().trim());
        o.setEmployeeCode(code.getText().trim().toUpperCase());
        o.setDepartmentId(department.getValue() == null ? 0 : department.getValue().getId());
        o.setDesignation(designation.getText().trim());
        o.setAssignedDistrict(district.getText().trim());
        o.setAssignedState(state.getText().trim());
        o.setPhone(phone.getText().trim().isEmpty() ? null : phone.getText().trim());
        o.setJoinDate(joined.getValue());
        o.setActive(active.isSelected());
        try {
            Officer saved = admin.saveOfficer(o, password.getText());
            reload();
            AlertHelper.info("Officer saved", saved.getFullName() + " saved."
                    + (editing == null ? " Login: " + saved.getEmployeeCode().toLowerCase() : ""));
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void resetPassword() {
        if (editing == null) {
            AlertHelper.warning("Select an officer", "Choose the officer first, then type the new password.");
            return;
        }
        try {
            admin.resetOfficerPassword(editing.getId(), password.getText());
            password.clear();
            AlertHelper.info("Password reset", "The new password for " + editing.getEmployeeCode().toLowerCase() + " is active.");
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
