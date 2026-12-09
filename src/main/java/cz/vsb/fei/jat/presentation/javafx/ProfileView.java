package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.Optional;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The signed-in account: who it is linked to, the customer's personal details
 * (USER accounts) and a password change.
 */
class ProfileView implements View {

    private final AuthService auth;
    private final CustomerService customers;
    private final RentalService rentals;
    private final User actor;

    private final VBox pane = new VBox();
    private final VBox accountCard = new VBox(8);
    private final TextField firstName = new TextField();
    private final TextField lastName = new TextField();
    private final TextField phone = new TextField();
    private final Label detailsError = error();
    private final PasswordField current = new PasswordField();
    private final PasswordField next = new PasswordField();
    private final PasswordField confirm = new PasswordField();
    private final Label passwordError = error();

    ProfileView(AuthService auth, CustomerService customers, RentalService rentals, User actor) {
        this.auth = auth;
        this.customers = customers;
        this.rentals = rentals;
        this.actor = actor;

        HBox header = Ui.header(actor.isAdmin() ? "Account" : "My profile",
                actor.isAdmin() ? "Your administrator account and password."
                        : "Your contact details and password.");
        accountCard.getStyleClass().add("card");

        VBox column = new VBox(16, accountCard);
        if (actor.customerId() != null) {
            column.getChildren().add(detailsCard());
        }
        column.getChildren().add(passwordCard());
        column.setMaxWidth(560);

        pane.getStyleClass().add("page");
        pane.getChildren().addAll(header, column);
    }

    @Override
    public Node pane() {
        return pane;
    }

    @Override
    public void setOnChange(Runnable listener) {
        // nothing else shows profile data
    }

    @Override
    public void refresh() {
        Label avatar = Ui.label(actor.username().substring(0, 1).toUpperCase(), "avatar");
        Label name = Ui.label(actor.username(), "card-title");
        Label role = Ui.pill(actor.isAdmin() ? "Administrator" : "Customer", "info");
        HBox who = new HBox(12, avatar, new VBox(4, name, role));
        who.setAlignment(Pos.CENTER_LEFT);
        accountCard.getChildren().setAll(Ui.section("Account"), who, Ui.label(linkText(), "muted"));

        if (actor.customerId() != null) {
            Customer customer = customers.getCustomer(actor, actor.customerId());
            firstName.setText(customer.firstName());
            lastName.setText(customer.lastName());
            phone.setText(customer.phone() == null ? "" : customer.phone());
        }
    }

    private String linkText() {
        if (actor.customerId() != null) {
            return "Rents as customer #" + actor.customerId() + ".";
        }
        Optional<Employee> employee = rentals.employeeOf(actor);
        return employee.map(e -> "Works as " + e.firstName() + " " + e.lastName() + ", branch "
                        + e.branch().name() + ". Rentals you create are processed by you.")
                .orElse("Not linked to an employee: you choose the employee for every rental.");
    }

    private VBox detailsCard() {
        GridPane grid = form();
        grid.addRow(0, Ui.label("First name *", "form-label"), firstName);
        grid.addRow(1, Ui.label("Last name *", "form-label"), lastName);
        grid.addRow(2, Ui.label("Phone", "form-label"), phone);
        Button save = new Button("Save details");
        save.getStyleClass().add("primary");
        save.setOnAction(e -> saveDetails());
        VBox card = new VBox(10, Ui.label("Personal details", "card-title"), grid, detailsError, save);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox passwordCard() {
        GridPane grid = form();
        grid.addRow(0, Ui.label("Current password", "form-label"), current);
        grid.addRow(1, Ui.label("New password", "form-label"), next);
        grid.addRow(2, Ui.label("New password again", "form-label"), confirm);
        Button change = new Button("Change password");
        change.getStyleClass().add("primary");
        change.setOnAction(e -> changePassword());
        VBox card = new VBox(10, Ui.label("Password", "card-title"), grid, passwordError, change);
        card.getStyleClass().add("card");
        return card;
    }

    private void saveDetails() {
        String phoneText = phone.getText() == null || phone.getText().isBlank()
                ? null : phone.getText().trim();
        try {
            customers.updateCustomer(actor, new Customer(actor.customerId(),
                    firstName.getText().trim(), lastName.getText().trim(), phoneText));
            detailsError.setVisible(false);
            Ui.toast("Your details were saved");
        } catch (RuntimeException e) {
            detailsError.setText(e.getMessage());
            detailsError.setVisible(true);
        }
    }

    private void changePassword() {
        if (!next.getText().equals(confirm.getText())) {
            passwordError.setText("The two new passwords do not match.");
            passwordError.setVisible(true);
            return;
        }
        try {
            auth.changePassword(actor, current.getText(), next.getText());
            passwordError.setVisible(false);
            current.clear();
            next.clear();
            confirm.clear();
            Ui.toast("Password changed");
        } catch (RuntimeException e) {
            passwordError.setText(e.getMessage());
            passwordError.setVisible(true);
        }
    }

    private static GridPane form() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        javafx.scene.layout.ColumnConstraints labels = new javafx.scene.layout.ColumnConstraints();
        labels.setMinWidth(140);
        javafx.scene.layout.ColumnConstraints fields = new javafx.scene.layout.ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().setAll(labels, fields);
        return grid;
    }

    private static Label error() {
        Label label = Ui.label("", "form-error");
        label.managedProperty().bind(label.visibleProperty());
        label.setVisible(false);
        return label;
    }
}
