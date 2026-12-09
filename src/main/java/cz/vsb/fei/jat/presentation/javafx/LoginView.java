package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;

import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Sign-in page shown in the main window before the application shell. The
 * "Create account" link opens {@link RegisterDialog}; a successful
 * registration signs the new user in.
 */
class LoginView {

    private final StackPane root = new StackPane();

    LoginView(AuthService auth, String storageLabel, Consumer<User> onSignedIn) {
        TextField username = new TextField();
        username.setPromptText("e.g. user");
        PasswordField password = new PasswordField();
        password.setPromptText("Your password");
        Label error = Ui.label("", "form-error");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);

        Button signIn = new Button("Sign in");
        signIn.getStyleClass().add("primary");
        signIn.setDefaultButton(true);
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setOnAction(e -> {
            try {
                onSignedIn.accept(auth.login(username.getText(), password.getText()));
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
                error.setVisible(true);
                password.clear();
                password.requestFocus();
            }
        });

        Hyperlink register = new Hyperlink("Create an account");
        register.setOnAction(e -> {
            RegisterDialog dialog = Ui.prepare(new RegisterDialog(auth));
            dialog.showAndWait().ifPresent(onSignedIn);
        });
        HBox registerRow = new HBox(4, Ui.label("New here?", "muted"), register);
        registerRow.setAlignment(Pos.CENTER);

        HBox logo = new HBox(10, Ui.icon(Ui.Icons.MOVIE, 30), Ui.label("Movie Rental", "login-title"));
        logo.getStyleClass().add("login-logo");
        logo.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10,
                logo,
                Ui.label("Sign in to browse the catalog and manage rentals.", "muted"),
                gap(6),
                Ui.label("Username", "form-label"), username,
                Ui.label("Password", "form-label"), password,
                error,
                gap(4),
                signIn,
                registerRow);
        card.getStyleClass().add("login-card");
        card.setMaxSize(380, Region.USE_PREF_SIZE);
        card.setPrefWidth(380);

        Label footer = Ui.label("Demo accounts: admin / admin \u00b7 user / user"
                + "   \u2022   storage: " + storageLabel, "login-footer");
        VBox column = new VBox(18, card, footer);
        column.setAlignment(Pos.CENTER);
        column.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        root.getStyleClass().add("login-root");
        root.getChildren().add(column);
        root.sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                username.requestFocus();
            }
        });
    }

    Parent root() {
        return root;
    }

    private static Region gap(double height) {
        Region gap = new Region();
        gap.setMinHeight(height);
        return gap;
    }
}
