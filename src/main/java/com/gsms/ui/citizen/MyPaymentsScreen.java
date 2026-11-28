package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.Disbursement;
import com.gsms.service.DisbursementService;
import com.gsms.ui.common.Ui;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.util.List;

public class MyPaymentsScreen {

    public Node build() throws GsmsException {
        List<Disbursement> payments = new DisbursementService().myPayments();
        TableView<Disbursement> table = Ui.table("No payments yet.");
        table.getColumns().add(Ui.col("Date", d -> Fmt.date(d.getDisbursementDate()), 110));
        table.getColumns().add(Ui.col("Scheme", Disbursement::getSchemeName, 230));
        table.getColumns().add(Ui.numberCol("Amount", Disbursement::getAmount, Fmt::money, 120));
        table.getColumns().add(Ui.col("Mode", Disbursement::getPaymentMode, 70));
        table.getColumns().add(Ui.col("Transaction ref", Disbursement::getTransactionRef, 190));
        table.getColumns().add(Ui.col("To account", Disbursement::getBankAccount, 160));
        table.getColumns().add(Ui.col("Status", Disbursement::getStatus, 100));
        table.setItems(FXCollections.observableArrayList(payments));

        double total = 0;
        for (Disbursement d : payments) {
            total += d.getAmount();
        }
        Label sum = Ui.sectionTitle("Total received: " + Fmt.money(total) + " in " + payments.size() + " payment(s)");
        return Ui.page("My Payments", "Benefits paid by Direct Benefit Transfer to your registered bank account.", sum, table);
    }
}
