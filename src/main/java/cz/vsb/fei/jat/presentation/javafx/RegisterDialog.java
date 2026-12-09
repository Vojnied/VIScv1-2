package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

//Registration form for a new customer account
class RegisterDialog extends Dialog<User> {

    RegisterDialog(AuthService authService) {
        setTitle("Create account");
        setHeaderText("Create a customer account");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Login name");
        PasswordField passwordField = new PasswordField();
        PasswordField confirmField = new PasswordField();
        TextField firstNameField = new TextField();
        TextField lastNameField = new TextField();
        TextField phoneField = new TextField();
        phoneField.setPromptText("Optional, e.g. +420 777 123 456");
        Label errorLabel = Ui.label("", "form-error");
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(6);
        grid.add(Ui.section("Account"), 0, 0, 2, 1);
        grid.addRow(1, Ui.label("Username *", "form-label"), usernameField);
        grid.addRow(2, Ui.label("Password *", "form-label"), passwordField);
        grid.addRow(3, Ui.label("Password again *", "form-label"), confirmField);
        Label customerSection = Ui.section("Customer details");
        GridPane.setMargin(customerSection, new Insets(12, 0, 0, 0));
        grid.add(customerSection, 0, 4, 2, 1);
        grid.addRow(5, Ui.label("First name *", "form-label"), firstNameField);
        grid.addRow(6, Ui.label("Last name *", "form-label"), lastNameField);
        grid.addRow(7, Ui.label("Phone", "form-label"), phoneField);
        GridPane.setHgrow(usernameField, Priority.ALWAYS);

        ButtonType createType = new ButtonType("Create account", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(createType, ButtonType.CANCEL);

        Button createButton = (Button) getDialogPane().lookupButton(createType);
        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (!passwordField.getText().equals(confirmField.getText())) {
                errorLabel.setText("The two passwords do not match.");
                errorLabel.setVisible(true);
                event.consume();
                return;
            }
            try {
                setResult(authService.register(usernameField.getText(), passwordField.getText(),
                        firstNameField.getText(), lastNameField.getText(), phoneField.getText()));
            } catch (RuntimeException e) {
                errorLabel.setText(e.getMessage());
                errorLabel.setVisible(true);
                event.consume();
            }
        });

        VBox content = new VBox(12, grid, errorLabel,
                Ui.label("An administrator account cannot be created here.", "hint"));
        content.setPrefWidth(420);
        getDialogPane().setContent(content);

        setResultConverter(buttonType -> buttonType == createType ? getResult() : null);
    }
}
