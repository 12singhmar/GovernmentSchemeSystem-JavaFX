package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.ApplicationStatus;
import com.gsms.service.ReportService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.HBox;

import java.util.Map;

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

        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setLabel("Applications");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setTitle("Applications by status");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(340);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<ApplicationStatus, Integer> e : status.entrySet()) {
            series.getData().add(new XYChart.Data<>(e.getKey().label(), e.getValue()));
        }
        chart.getData().add(series);

        return Ui.page("Administrator overview", "System-wide figures. Use the menu to manage schemes, officers and citizens.",
                stats, Ui.card(chart));
    }
}
