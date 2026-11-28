package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.Scheme;
import com.gsms.service.AdminService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.Comparator;
import java.util.List;

public class FundPoolScreen {

    public Node build() throws GsmsException {
        List<Scheme> schemes = new AdminService().schemes();
        schemes.sort(Comparator.comparingDouble((Scheme s) -> s.getFundPool().getUtilisationPercent()).reversed());

        TableView<Scheme> table = Ui.table("No fund pools.");
        table.getColumns().add(Ui.col("Scheme", Scheme::getName, 210));
        table.getColumns().add(Ui.col("Year", s -> s.getFundPool().getFinancialYear(), 70));
        table.getColumns().add(Ui.numberCol("Budget", s -> s.getFundPool().getTotalBudget(), Fmt::money, 170));
        table.getColumns().add(Ui.numberCol("Paid out", s -> s.getFundPool().getDisbursedAmount(), Fmt::money, 150));
        table.getColumns().add(Ui.numberCol("Remaining", s -> s.getFundPool().getRemaining(), Fmt::money, 170));

        TableColumn<Scheme, Double> used = new TableColumn<>("Used");
        used.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getFundPool().getUtilisationPercent()));
        used.setCellFactory(c -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();

            @Override
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    bar.setProgress(Math.max(v / 100.0, 0.01));
                    bar.setPrefWidth(80);
                    setGraphic(bar);
                    setText(Fmt.percent(v));
                }
            }
        });
        used.setPrefWidth(160);
        table.getColumns().add(used);

        TableColumn<Scheme, String> health = Ui.col("Health", s -> s.getFundPool().getBudgetStatus(), 90);
        health.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                getStyleClass().removeAll("ok", "warn", "bad");
                setText(empty ? null : v);
                if (!empty && v != null) {
                    getStyleClass().add("CRITICAL".equals(v) ? "bad" : "MODERATE".equals(v) ? "warn" : "ok");
                }
            }
        });
        table.getColumns().add(health);
        table.setItems(FXCollections.observableArrayList(schemes));

        double budget = 0;
        double paid = 0;
        for (Scheme s : schemes) {
            budget += s.getFundPool().getTotalBudget();
            paid += s.getFundPool().getDisbursedAmount();
        }
        HBox stats = new HBox(12, Ui.statCard("Total budget", Fmt.money(budget)), Ui.statCard("Paid out", Fmt.money(paid)),
                Ui.statCard("Remaining", Fmt.money(budget - paid)));
        return Ui.page("Fund Pool Overview", "Budgets are changed on the Schemes & Rules screen. CRITICAL means 90% or more is used.",
                stats, table);
    }
}
