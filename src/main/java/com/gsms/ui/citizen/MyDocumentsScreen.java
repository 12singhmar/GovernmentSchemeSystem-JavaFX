package com.gsms.ui.citizen;

import com.gsms.exception.GsmsException;
import com.gsms.model.CitizenDocument;
import com.gsms.service.CitizenService;
import com.gsms.ui.common.Ui;
import com.gsms.util.AlertHelper;
import com.gsms.util.Fmt;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/** Document records (type and number). Officers verify them during review. */
public class MyDocumentsScreen {

    private final CitizenService service = new CitizenService();
    private TableView<CitizenDocument> table;

    public Node build() throws GsmsException {
        table = Ui.table("No documents added yet.");
        table.getColumns().add(Ui.col("Type", CitizenDocument::getDocType, 150));
        table.getColumns().add(Ui.col("Number", CitizenDocument::getDocNumber, 200));
        table.getColumns().add(Ui.col("Added on", d -> Fmt.date(d.getUploadDate()), 110));
        table.getColumns().add(Ui.col("Status", CitizenDocument::getStatus, 110));
        reload();

        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(CitizenDocument.TYPES));
        type.setPromptText("Document type");
        TextField number = Ui.field("Document number");
        number.setPrefWidth(240);
        Button add = Ui.button("Add document", "primary");
        add.setOnAction(e -> {
            try {
                service.addDocument(type.getValue(), number.getText());
                number.clear();
                type.setValue(null);
                reload();
            } catch (GsmsException ex) {
                AlertHelper.showError(ex);
            }
        });
        Button remove = new Button("Remove selected");
        remove.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        remove.setOnAction(e -> {
            CitizenDocument d = table.getSelectionModel().getSelectedItem();
            if (AlertHelper.confirm("Remove " + d.getDocType() + "?", "Only pending documents can be removed.")) {
                try {
                    service.removeDocument(d.getId());
                    reload();
                } catch (GsmsException ex) {
                    AlertHelper.showError(ex);
                }
            }
        });

        return Ui.page("My Documents", "Add the documents you hold. An officer marks them verified while reviewing your application.",
                Ui.card(Ui.sectionTitle("Add a document"), Ui.row(type, number, add)), table, Ui.row(remove));
    }

    private void reload() throws GsmsException {
        table.setItems(FXCollections.observableArrayList(service.myDocuments()));
    }
}
