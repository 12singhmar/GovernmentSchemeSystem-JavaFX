package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Department;
import com.gsms.model.EligibilityRule;
import com.gsms.model.FundPool;
import com.gsms.model.Scheme;
import com.gsms.service.AdminService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import com.gsms.util.Validator;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Scheme details, eligibility rules and budget edited together and saved in one transaction. */
public class SchemesScreen {

    private final AdminService admin = new AdminService();
    private TableView<Scheme> table;
    private Scheme editing;

    private final TextField name = Ui.field("Scheme name");
    private final TextField code = Ui.field("e.g. KSY-2019");
    private final ComboBox<Department> department = new ComboBox<>();
    private final ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("MAJOR", "MINOR"));
    private final DatePicker launch = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final TextField base = Ui.field("Base amount");
    private final TextField max = Ui.field("Maximum amount");
    private final TextField states = Ui.field("ALL or comma list of states");
    private final TextArea description = new TextArea();
    private final CheckBox active = new CheckBox("Active");

    private final TextField minAge = Ui.field("0-120");
    private final TextField maxAge = Ui.field("0-120");
    private final TextField minIncome = Ui.field("0");
    private final TextField maxIncome = Ui.field("blank = no limit");
    private final CheckBox sc = new CheckBox("SC");
    private final CheckBox st = new CheckBox("ST");
    private final CheckBox obc = new CheckBox("OBC");
    private final CheckBox gen = new CheckBox("GEN");
    private final ComboBox<String> location = new ComboBox<>(FXCollections.observableArrayList("ALL", "RURAL", "URBAN"));
    private final ComboBox<String> gender = new ComboBox<>(FXCollections.observableArrayList("ALL", "F", "M"));
    private final TextField minLand = Ui.field("0");

    private final TextField finYear = Ui.field("e.g. 2026-27");
    private final TextField budget = Ui.field("Total budget");

    public Node build() throws GsmsException {
        department.getItems().addAll(admin.departments());
        description.setPrefRowCount(2);
        description.setWrapText(true);

        table = Ui.table("No schemes.");
        table.getColumns().add(Ui.col("Code", Scheme::getCode, 90));
        table.getColumns().add(Ui.col("Scheme", Scheme::getName, 210));
        table.getColumns().add(Ui.col("Department", Scheme::getDepartmentName, 220));
        table.getColumns().add(Ui.col("Type", Scheme::getSchemeType, 60));
        table.getColumns().add(Ui.col("Status", Scheme::getStatusText, 80));
        table.getColumns().add(Ui.col("Rules", s -> s.getRule() == null ? "-" : s.getRule().describe(), 300));
        table.setPrefHeight(230);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, s) -> load(s));
        reload();

        GridPane details = Ui.wideForm();
        Ui.put(details, 0, 0, "Name *", name);
        Ui.put(details, 0, 1, "Code *", code);
        Ui.put(details, 1, 0, "Department *", department);
        Ui.put(details, 1, 1, "Type", type);
        Ui.put(details, 2, 0, "Launch date *", launch);
        Ui.put(details, 2, 1, "End date", end);
        Ui.put(details, 3, 0, "Base benefit (₹) *", base);
        Ui.put(details, 3, 1, "Max benefit (₹) *", max);
        Ui.put(details, 4, 0, "States", states);
        Ui.put(details, 4, 1, "", active);
        Ui.put(details, 5, 0, "Description", description);
        GridPane.setColumnSpan(description, 3);

        GridPane rules = Ui.wideForm();
        Ui.put(rules, 0, 0, "Min age", minAge);
        Ui.put(rules, 0, 1, "Max age", maxAge);
        Ui.put(rules, 1, 0, "Min income (₹)", minIncome);
        Ui.put(rules, 1, 1, "Max income (₹)", maxIncome);
        Ui.put(rules, 2, 0, "Categories", Ui.row(sc, st, obc, gen));
        Ui.put(rules, 2, 1, "Location", location);
        Ui.put(rules, 3, 0, "Gender", gender);
        Ui.put(rules, 3, 1, "Min land (acres)", minLand);

        GridPane pool = Ui.wideForm();
        Ui.put(pool, 0, 0, "Financial year *", finYear);
        Ui.put(pool, 0, 1, "Total budget (₹) *", budget);

        Button newBtn = new Button("New scheme");
        newBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            load(null);
        });
        Button save = Ui.button("Save scheme, rules & budget", "primary");
        save.setOnAction(e -> save());
        Button toggle = new Button("Activate / deactivate");
        toggle.setOnAction(e -> toggleActive());
        Button delete = Ui.button("Delete", "danger");
        delete.setOnAction(e -> delete());

        load(null);
        return Ui.page("Schemes & Eligibility Rules", "Select a scheme to edit it, or start a new one.",
                table,
                Ui.card(Ui.sectionTitle("Scheme"), details),
                Ui.card(Ui.sectionTitle("Eligibility rules"), rules),
                Ui.card(Ui.sectionTitle("Fund pool"), pool),
                Ui.row(newBtn, save, toggle, delete));
    }

    private void reload() throws GsmsException {
        table.setItems(FXCollections.observableArrayList(admin.schemes()));
    }

    private void load(Scheme s) {
        editing = s;
        EligibilityRule r = s == null || s.getRule() == null ? new EligibilityRule() : s.getRule();
        FundPool p = s == null ? null : s.getFundPool();
        name.setText(s == null ? "" : s.getName());
        code.setText(s == null ? "" : s.getCode());
        department.setValue(null);
        if (s != null) {
            for (Department d : department.getItems()) {
                if (d.getId() == s.getDepartmentId()) {
                    department.setValue(d);
                }
            }
        }
        type.setValue(s == null ? "MAJOR" : s.getSchemeType());
        launch.setValue(s == null ? LocalDate.now() : s.getLaunchDate());
        end.setValue(s == null ? null : s.getEndDate());
        base.setText(s == null ? "" : String.format("%.2f", s.getBaseBenefitAmount()));
        max.setText(s == null ? "" : String.format("%.2f", s.getMaxBenefitAmount()));
        states.setText(s == null ? "ALL" : s.getApplicableStates());
        description.setText(s == null ? "" : s.getDescription());
        active.setSelected(s == null || s.isActive());

        minAge.setText(String.valueOf(r.getMinAge()));
        maxAge.setText(String.valueOf(r.getMaxAge()));
        minIncome.setText(String.format("%.0f", r.getMinIncome()));
        maxIncome.setText(r.getMaxIncome() == null ? "" : String.format("%.0f", r.getMaxIncome()));
        Set<String> cats = r.getCategorySet();
        boolean all = cats.isEmpty();
        sc.setSelected(all || cats.contains("SC"));
        st.setSelected(all || cats.contains("ST"));
        obc.setSelected(all || cats.contains("OBC"));
        gen.setSelected(all || cats.contains("GEN"));
        location.setValue(r.getLocationType());
        gender.setValue(r.getGenderRestriction());
        minLand.setText(String.valueOf(r.getMinLandAcres()));

        finYear.setText(p == null ? currentFinancialYear() : p.getFinancialYear());
        budget.setText(p == null ? "" : String.format("%.2f", p.getTotalBudget()));
        budget.setPromptText(p == null ? "Total budget" : "Already paid: " + Fmt.money(p.getDisbursedAmount()));
    }

    private static String currentFinancialYear() {
        LocalDate t = LocalDate.now();
        int start = t.getMonthValue() >= 4 ? t.getYear() : t.getYear() - 1;
        return start + "-" + String.format("%02d", (start + 1) % 100);
    }

    private void save() {
        Validator v = new Validator();
        Scheme s = new Scheme();
        s.setId(editing == null ? 0 : editing.getId());
        s.setName(name.getText().trim());
        s.setCode(code.getText().trim().toUpperCase());
        s.setDepartmentId(department.getValue() == null ? 0 : department.getValue().getId());
        s.setSchemeType(type.getValue());
        s.setLaunchDate(launch.getValue());
        s.setEndDate(end.getValue());
        s.setBaseBenefitAmount(v.parseDouble("Base benefit", base.getText(), 0));
        s.setMaxBenefitAmount(v.parseDouble("Max benefit", max.getText(), 0));
        s.setApplicableStates(Validator.isBlank(states.getText()) ? "ALL" : states.getText().trim());
        s.setDescription(description.getText());
        s.setActive(active.isSelected());

        EligibilityRule r = new EligibilityRule();
        r.setMinAge(v.parseInt("Min age", minAge.getText(), 0));
        r.setMaxAge(v.parseInt("Max age", maxAge.getText(), 120));
        r.setMinIncome(Validator.isBlank(minIncome.getText()) ? 0 : v.parseDouble("Min income", minIncome.getText(), 0));
        r.setMaxIncome(v.parseOptionalDouble("Max income", maxIncome.getText()));
        List<String> cats = new ArrayList<>();
        if (sc.isSelected()) cats.add("SC");
        if (st.isSelected()) cats.add("ST");
        if (obc.isSelected()) cats.add("OBC");
        if (gen.isSelected()) cats.add("GEN");
        v.check(!cats.isEmpty(), "Select at least one category.");
        r.setAllowedCategories(cats.size() == 4 ? "ALL" : String.join(",", cats));
        r.setLocationType(location.getValue());
        r.setGenderRestriction(gender.getValue());
        r.setMinLandAcres(Validator.isBlank(minLand.getText()) ? 0 : v.parseDouble("Min land", minLand.getText(), 0));
        s.setRule(r);

        FundPool p = new FundPool();
        p.setFinancialYear(finYear.getText().trim());
        p.setTotalBudget(v.parseDouble("Total budget", budget.getText(), 0));
        s.setFundPool(p);

        try {
            v.throwIfInvalid();
            Scheme saved = admin.saveScheme(s);
            reload();
            AlertHelper.info("Scheme saved", saved.getName() + " has been saved with its rules and budget.");
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void toggleActive() {
        if (editing == null) {
            AlertHelper.warning("Select a scheme", "Choose a scheme first.");
            return;
        }
        try {
            admin.setSchemeActive(editing.getId(), !editing.isActive());
            reload();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }

    private void delete() {
        if (editing == null) {
            AlertHelper.warning("Select a scheme", "Choose a scheme first.");
            return;
        }
        if (!AlertHelper.confirm("Delete " + editing.getName() + "?", "Its rules and fund pool are deleted too. This cannot be undone.")) {
            return;
        }
        try {
            admin.deleteScheme(editing.getId());
            reload();
            load(null);
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
