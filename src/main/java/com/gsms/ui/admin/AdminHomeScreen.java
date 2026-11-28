package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.ApplicationStatus;
import com.gsms.service.ReportService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.util.Map;

/** First admin page: totals across the whole system and how many applications are in each status. */
public class AdminHomeScreen {

    public Node build() throws GsmsException {
        ReportService reports = new ReportService();
        Map<String, Integer> counts = reports.overviewCounts();
        Map<ApplicationStatus, Integer> status = reports.statusCounts();

        HBox stats = new HBox(12);
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            stats.getChildren().add(Ui.statCard(e.getKey(), String.valueOf(e.getValue())));
        }
        stats.getChildren().add(Ui.statCard("Paid out", Fmt.money(reports.totalDisbursed())));

        GridPane grid = new GridPane();
        grid.setHgap(40);
        grid.setVgap(8);
        int row = 0;
        for (Map.Entry<ApplicationStatus, Integer> e : status.entrySet()) {
            Label name = new Label(e.getKey().label());
            name.getStyleClass().add("status-" + e.getKey().name());
            grid.add(name, 0, row);
            grid.add(new Label(String.valueOf(e.getValue())), 1, row);
            row++;
        }

        return Ui.page("Administrator overview", "System-wide figures. Use the menu to manage schemes, officers and citizens.",
                stats, Ui.card(Ui.sectionTitle("Applications by status"), grid));
    }
}
