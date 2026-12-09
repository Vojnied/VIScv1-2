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
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Self-registration form. Creates a USER account linked to a new Customer row
 * (username, password and the customer's name/phone); admins are seeded only.
 */
class RegisterDialog extends Dialog<User> {

    RegisterDialog(AuthService auth) {
        setTitle("Register");
        setHeaderText("Create a user account. An admin account cannot be created here.");

        TextField username = new TextField();
        username.setPromptText("Username");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Password again");
        TextField firstName = new TextField();
        firstName.setPromptText("First name *");
        TextField lastName = new TextField();
        lastName.setPromptText("Last name *");
        TextField phone = new TextField();
        phone.setPromptText("Phone (optional)");

        ButtonType create = new ButtonType("Create account", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);

        Button createButton = (Button) getDialogPane().lookupButton(create);
        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (!password.getText().equals(confirm.getText())) {
                FxError.show("The two passwords do not match.");
                event.consume();
                return;
            }
            try {
                setResult(auth.register(username.getText(), password.getText(),
                        firstName.getText(), lastName.getText(), phone.getText()));
            } catch (RuntimeException e) {
                FxError.show(e.getMessage());
                event.consume();
            }
        });

        VBox form = new VBox(10,
                new Label("Username"), username,
                new Label("Password"), password,
                new Label("Password again"), confirm,
                new Label("Customer details"), firstName, lastName, phone);
        form.setPrefWidth(340);
        getDialogPane().setContent(form);
        getDialogPane().setMinWidth(Region.USE_PREF_SIZE);

        // Keep the User stored by the create-button filter instead of letting
        // JavaFX cast the clicked ButtonType to User.
        setResultConverter(buttonType -> buttonType == create ? getResult() : null);
    }
}
