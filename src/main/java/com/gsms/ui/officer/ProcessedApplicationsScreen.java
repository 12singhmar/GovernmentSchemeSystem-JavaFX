package com.gsms.ui.officer;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.service.ApplicationService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;

import java.util.Comparator;
import java.util.List;

public class ProcessedApplicationsScreen {

    public Node build() throws GsmsException {
        List<Application> done = new ApplicationService().processedForMyDepartment();
        done.sort(Comparator.comparing(Application::getDecisionDate, Comparator.nullsLast(Comparator.reverseOrder())));
        FilteredList<Application> filtered = new FilteredList<>(FXCollections.observableArrayList(done), a -> true);

        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("All", "APPROVED", "DISBURSED", "REJECTED"));
        status.setValue("All");
        status.setOnAction(e -> filtered.setPredicate(a -> "All".equals(status.getValue())
                || a.getStatus() == ApplicationStatus.valueOf(status.getValue())));

        TableView<Application> table = Ui.table("No decisions yet.");
        table.getColumns().add(Ui.col("Reference", Application::getReferenceNo, 155));
        table.getColumns().add(Ui.col("Applicant", Application::getCitizenName, 170));
        table.getColumns().add(Ui.col("Scheme", Application::getSchemeName, 200));
        table.getColumns().add(Ui.statusCol(Application::getStatus));
        table.getColumns().add(Ui.col("Decided on", a -> Fmt.date(a.getDecisionDate()), 100));
        table.getColumns().add(Ui.col("Officer", Application::getOfficerName, 150));
        table.getColumns().add(Ui.col("Benefit", a -> Fmt.money(a.getBenefitAmount()), 110));
        table.getColumns().add(Ui.col("Reason / remarks",
                a -> a.getRejectionReason() != null ? a.getRejectionReason() : a.getRemarks(), 200));
        table.setItems(filtered);
        return Ui.page("Processed Applications", null,
                Ui.row(new javafx.scene.control.Label("Status"), status), table);
    }
}
