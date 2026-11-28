package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Citizen;
import com.gsms.model.UserAccount;
import com.gsms.service.AdminService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Map;

public class CitizensScreen {

    private final AdminService admin = new AdminService();
    private TableView<Citizen> table;
    private Map<Integer, UserAccount> logins;
    private TextField search;
    private Label count;

    public Node build() throws GsmsException {
        search = Ui.field("Search name, Aadhaar, district or state");
        search.setPrefWidth(320);
        Button go = Ui.button("Search", "primary");
        go.setDefaultButton(true);
        go.setOnAction(e -> reloadSafely());
        count = Ui.muted("");

        table = Ui.table("No citizens match.");
        table.getColumns().add(Ui.col("#", Citizen::getId, 50));
        table.getColumns().add(Ui.col("Name", Citizen::getFullName, 170));
        table.getColumns().add(Ui.col("Aadhaar", Citizen::getMaskedAadhaar, 120));
        table.getColumns().add(Ui.col("Age", Citizen::getAge, 45));
        table.getColumns().add(Ui.col("Cat.", Citizen::getCategory, 50));
        table.getColumns().add(Ui.numberCol("Income", Citizen::getAnnualIncome, Fmt::money, 110));
        table.getColumns().add(Ui.col("District", Citizen::getDistrict, 110));
        table.getColumns().add(Ui.col("State", Citizen::getState, 120));
        table.getColumns().add(Ui.col("Verified", c -> c.isVerified() ? "Yes" : "No", 65));
        table.getColumns().add(Ui.col("Login", c -> loginText(c.getId()), 130));
        reload();

        Button verify = new Button("Verify / unverify profile");
        verify.setOnAction(e -> {
            Citizen c = table.getSelectionModel().getSelectedItem();
            if (c == null) {
                return;
            }
            try {
                admin.setCitizenVerified(c.getId(), !c.isVerified());
                reload();
            } catch (GsmsException ex) {
                AlertHelper.showError(ex);
            }
        });
        Button toggle = new Button("Enable / disable login");
        toggle.setOnAction(e -> {
            Citizen c = table.getSelectionModel().getSelectedItem();
            UserAccount u = c == null ? null : logins.get(c.getId());
            if (u == null) {
                return;
            }
            try {
                admin.setLoginActive(u.getUserId(), !u.isActive());
                reload();
            } catch (GsmsException ex) {
                AlertHelper.showError(ex);
            }
        });
        verify.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        toggle.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        return Ui.page("Manage Citizens", "Verify registrations and enable or disable citizen logins.",
                Ui.row(search, go, count), table, Ui.row(verify, toggle));
    }

    private String loginText(int citizenId) {
        UserAccount u = logins.get(citizenId);
        return u == null ? "-" : u.getUsername() + (u.isActive() ? "" : " (disabled)");
    }

    private void reload() throws GsmsException {
        logins = admin.citizenLogins();
        List<Citizen> list = admin.citizens(search.getText());
        table.setItems(FXCollections.observableArrayList(list));
        count.setText(list.size() + " citizen(s)");
    }

    private void reloadSafely() {
        try {
            reload();
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        }
    }
}
