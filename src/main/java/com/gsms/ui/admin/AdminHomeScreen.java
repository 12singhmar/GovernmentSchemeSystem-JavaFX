package com.gsms.ui.admin;

import com.gsms.exception.GsmsException;
import com.gsms.model.ApplicationStatus;
import com.gsms.service.ReportService;
import com.gsms.service.SchemeService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.scene.Node;

import java.util.Map;

// First admin page: applications by outcome, money paid, and how much of each scheme's budget is used.
public class AdminHomeScreen {

    public Node build() throws GsmsException {
        ReportService reports = new ReportService();
        Map<String, Integer> counts = reports.overviewCounts();
        Map<ApplicationStatus, Integer> status = reports.statusCounts();

        int pending = status.getOrDefault(ApplicationStatus.SUBMITTED, 0) + status.getOrDefault(ApplicationStatus.UNDER_REVIEW, 0);
        int approved = status.getOrDefault(ApplicationStatus.APPROVED, 0) + status.getOrDefault(ApplicationStatus.DISBURSED, 0);
        int rejected = status.getOrDefault(ApplicationStatus.REJECTED, 0);

        StringBuilder line = new StringBuilder();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (line.length() > 0) {
                line.append("  ·  ");
            }
            line.append(e.getValue()).append(' ').append(e.getKey().toLowerCase());
        }

        return Ui.page("Overview", line.toString(),
                Ui.stats(
                        Ui.stat("Pending review", String.valueOf(pending), "amber"),
                        Ui.stat("Approved and paid", String.valueOf(approved), "green"),
                        Ui.stat("Rejected", String.valueOf(rejected), "red"),
                        Ui.stat("Paid out", Fmt.money(reports.totalDisbursed()), "")),
                Ui.sectionTitle("Fund utilisation by scheme"),
                Ui.card(Ui.fundBars(new SchemeService().allSchemes())));
    }
}
