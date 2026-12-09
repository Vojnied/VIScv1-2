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
 * Sign-in dialog shown before the main window. Its Register button opens
 * {@link RegisterDialog}; a successful registration signs the new user in.
 */
class LoginDialog extends Dialog<User> {

    LoginDialog(AuthService auth) {
        setTitle("Sign in");
        setHeaderText("Log in with your account or register as a new user.");

        TextField username = new TextField();
        username.setPromptText("Username");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");

        ButtonType login = new ButtonType("Log in", ButtonBar.ButtonData.OK_DONE);
        ButtonType register = new ButtonType("Register...", ButtonBar.ButtonData.OTHER);
        getDialogPane().getButtonTypes().addAll(login, register, ButtonType.CANCEL);

        Button loginButton = (Button) getDialogPane().lookupButton(login);
        loginButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                setResult(auth.login(username.getText(), password.getText()));
            } catch (RuntimeException e) {
                FxError.show(e.getMessage());
                event.consume();
            }
        });

        Button registerButton = (Button) getDialogPane().lookupButton(register);
        registerButton.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            RegisterDialog dialog = new RegisterDialog(auth);
            dialog.showAndWait().ifPresent(user -> {
                setResult(user);
                close();
            });
        });

        VBox form = new VBox(10,
                new Label("Username"), username,
                new Label("Password"), password);
        form.setPrefWidth(320);
        getDialogPane().setContent(form);
        getDialogPane().setMinWidth(Region.USE_PREF_SIZE);

        // Dialog requires a converter whenever R is not ButtonType/Void; it
        // turns the clicked button into the result, so keep the User that the
        // button filters stored above instead of letting JavaFX cast the
        // ButtonType to User.
        setResultConverter(buttonType -> buttonType == login ? getResult() : null);
    }
}
