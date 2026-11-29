package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.ApplicationStatus;
import com.gsms.model.Scheme;
import com.gsms.service.ReportService;
import com.gsms.service.SchemeService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** First admin page: system totals, applications by status, and money per scheme. */
public class AdminHomeScreen {

    public Node build() throws GsmsException {
        ReportService reports = new ReportService();
        Map<String, Integer> counts = reports.overviewCounts();
        Map<ApplicationStatus, Integer> status = reports.statusCounts();

        List<String> pairs = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            pairs.add(e.getKey());
            pairs.add(String.valueOf(e.getValue()));
        }
        pairs.add("Paid out");
        pairs.add(Fmt.money(reports.totalDisbursed()));

        // one line of status labels with their counts, e.g. [Submitted] 4  [Under review] 3 ...
        HBox byStatus = new HBox(18);
        for (Map.Entry<ApplicationStatus, Integer> e : status.entrySet()) {
            HBox item = new HBox(6, Ui.statusLabel(e.getKey()), new javafx.scene.control.Label(String.valueOf(e.getValue())));
            item.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            byStatus.getChildren().add(item);
        }

        TableView<Scheme> schemes = Ui.table("No schemes.");
        schemes.getColumns().add(Ui.col("Scheme", Scheme::getName, 240));
        schemes.getColumns().add(Ui.col("Department", Scheme::getDepartmentName, 200));
        schemes.getColumns().add(Ui.col("Budget", s -> Fmt.money(s.getFundPool().getTotalBudget()), 130));
        schemes.getColumns().add(Ui.col("Paid out", s -> Fmt.money(s.getFundPool().getDisbursedAmount()), 130));
        schemes.getColumns().add(Ui.col("Used", s -> Fmt.percent(s.getFundPool().getUtilisationPercent()), 70));
        schemes.setItems(FXCollections.observableArrayList(new SchemeService().allSchemes()));
        Ui.fitRows(schemes, schemes.getItems().size());

        return Ui.page("Overview", null,
                Ui.summaryRow(pairs.toArray(new String[0])),
                Ui.sectionTitle("Applications by status"), byStatus,
                Ui.sectionTitle("Schemes"), schemes);
    }
}
