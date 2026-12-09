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

//Form for editing a customer
class CustomerDialog extends Dialog<Customer> {

    CustomerDialog(CustomerService customerService, User actor, Customer customer) {
        Ui.styleDialog(this);
        setTitle("Edit customer");
        setHeaderText("Edit customer #" + customer.id());

        TextField firstNameField = new TextField(customer.firstName());
        TextField lastNameField = new TextField(customer.lastName());
        TextField phoneField = new TextField(customer.phone() == null ? "" : customer.phone());
        phoneField.setPromptText("optional");
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        grid.addRow(0, Ui.label("First name *", "form-label"), firstNameField);
        grid.addRow(1, Ui.label("Last name *", "form-label"), lastNameField);
        grid.addRow(2, Ui.label("Phone", "form-label"), phoneField);
        GridPane.setHgrow(firstNameField, Priority.ALWAYS);

        Label errorLabel = Ui.label("", "form-error");
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        VBox content = new VBox(12, grid, errorLabel);
        content.setPrefWidth(380);
        getDialogPane().setContent(content);

        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        Button saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                String phoneText = phoneField.getText().isBlank() ? null : phoneField.getText().trim();
                setResult(customerService.updateCustomer(actor, new Customer(customer.id(),
                        firstNameField.getText().trim(), lastNameField.getText().trim(), phoneText)));
            } catch (RuntimeException e) {
                errorLabel.setText(e.getMessage());
                errorLabel.setVisible(true);
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == saveType ? getResult() : null);
    }
}
