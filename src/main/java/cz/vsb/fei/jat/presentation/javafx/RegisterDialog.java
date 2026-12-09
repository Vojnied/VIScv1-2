package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;

import javafx.event.ActionEvent;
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

/**
 * Self-registration form. Creates a USER account linked to a new Customer row
 * (username, password and the customer's name/phone); admins are seeded only.
 */
class RegisterDialog extends Dialog<User> {

    RegisterDialog(AuthService auth) {
        setTitle("Create account");
        setHeaderText("Create a customer account");

        TextField username = new TextField();
        username.setPromptText("Login name");
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();
        TextField firstName = new TextField();
        TextField lastName = new TextField();
        TextField phone = new TextField();
        phone.setPromptText("Optional, e.g. +420 777 123 456");
        Label error = Ui.label("", "form-error");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(6);
        grid.add(Ui.section("Account"), 0, 0, 2, 1);
        grid.addRow(1, Ui.label("Username *", "form-label"), username);
        grid.addRow(2, Ui.label("Password *", "form-label"), password);
        grid.addRow(3, Ui.label("Password again *", "form-label"), confirm);
        Label personal = Ui.section("Customer details");
        GridPane.setMargin(personal, new javafx.geometry.Insets(12, 0, 0, 0));
        grid.add(personal, 0, 4, 2, 1);
        grid.addRow(5, Ui.label("First name *", "form-label"), firstName);
        grid.addRow(6, Ui.label("Last name *", "form-label"), lastName);
        grid.addRow(7, Ui.label("Phone", "form-label"), phone);
        GridPane.setHgrow(username, Priority.ALWAYS);

        ButtonType create = new ButtonType("Create account", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);

        Button createButton = (Button) getDialogPane().lookupButton(create);
        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (!password.getText().equals(confirm.getText())) {
                error.setText("The two passwords do not match.");
                error.setVisible(true);
                event.consume();
                return;
            }
            try {
                setResult(auth.register(username.getText(), password.getText(),
                        firstName.getText(), lastName.getText(), phone.getText()));
            } catch (RuntimeException e) {
                error.setText(e.getMessage());
                error.setVisible(true);
                event.consume();
            }
        });

        VBox content = new VBox(12, grid, error,
                Ui.label("An administrator account cannot be created here.", "hint"));
        content.setPrefWidth(420);
        getDialogPane().setContent(content);

        // Keep the User stored by the create-button filter instead of letting
        // JavaFX cast the clicked ButtonType to User.
        setResultConverter(buttonType -> buttonType == create ? getResult() : null);
    }
}
