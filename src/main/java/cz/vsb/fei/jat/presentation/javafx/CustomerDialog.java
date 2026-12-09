package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CustomerService;

import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Edits the name and phone of an existing customer.
 */
class CustomerDialog extends Dialog<Customer> {

    CustomerDialog(CustomerService customers, User actor, Customer customer) {
        Ui.prepare(this);
        setTitle("Edit customer");
        setHeaderText("Edit customer #" + customer.id());

        TextField first = new TextField(customer.firstName());
        TextField last = new TextField(customer.lastName());
        TextField phone = new TextField(customer.phone() == null ? "" : customer.phone());
        phone.setPromptText("optional");
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        grid.addRow(0, Ui.label("First name *", "form-label"), first);
        grid.addRow(1, Ui.label("Last name *", "form-label"), last);
        grid.addRow(2, Ui.label("Phone", "form-label"), phone);
        GridPane.setHgrow(first, Priority.ALWAYS);

        Label error = Ui.label("", "form-error");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        VBox content = new VBox(12, grid, error);
        content.setPrefWidth(380);
        getDialogPane().setContent(content);

        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        Button saveButton = (Button) getDialogPane().lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                String phoneText = phone.getText().isBlank() ? null : phone.getText().trim();
                setResult(customers.updateCustomer(actor, new Customer(customer.id(),
                        first.getText().trim(), last.getText().trim(), phoneText)));
            } catch (RuntimeException e) {
                error.setText(e.getMessage());
                error.setVisible(true);
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == save ? getResult() : null);
    }
}
