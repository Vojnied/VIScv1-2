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
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

//Account details and password change
class ProfileView implements View {

    private final AuthService authService;
    private final CustomerService customerService;
    private final RentalService rentalService;
    private final User actor;

    private final VBox pane = new VBox();
    private final VBox accountCard = new VBox(8);
    private final TextField firstNameField = new TextField();
    private final TextField lastNameField = new TextField();
    private final TextField phoneField = new TextField();
    private final Label detailsError = hiddenErrorLabel();
    private final PasswordField currentPasswordField = new PasswordField();
    private final PasswordField newPasswordField = new PasswordField();
    private final PasswordField confirmPasswordField = new PasswordField();
    private final Label passwordError = hiddenErrorLabel();

    ProfileView(AuthService authService, CustomerService customerService,
                RentalService rentalService, User actor) {
        this.authService = authService;
        this.customerService = customerService;
        this.rentalService = rentalService;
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
    }

    @Override
    public void refresh() {
        Label avatar = Ui.label(actor.username().substring(0, 1).toUpperCase(), "avatar");
        Label name = Ui.label(actor.username(), "card-title");
        Label role = Ui.pill(actor.isAdmin() ? "Administrator" : "Customer", "info");
        HBox identity = new HBox(12, avatar, new VBox(4, name, role));
        identity.setAlignment(Pos.CENTER_LEFT);
        accountCard.getChildren().setAll(Ui.section("Account"), identity, Ui.label(accountLinkText(), "muted"));

        if (actor.customerId() != null) {
            Customer customer = customerService.getCustomer(actor, actor.customerId());
            firstNameField.setText(customer.firstName());
            lastNameField.setText(customer.lastName());
            phoneField.setText(customer.phone() == null ? "" : customer.phone());
        }
    }

    private String accountLinkText() {
        if (actor.customerId() != null) {
            return "Rents as customer #" + actor.customerId() + ".";
        }
        Optional<Employee> employee = rentalService.employeeOf(actor);
        return employee.map(linked -> "Works as " + linked.firstName() + " " + linked.lastName()
                        + ", branch " + linked.branch().name() + ". Rentals you create are processed by you.")
                .orElse("Not linked to an employee: you choose the employee for every rental.");
    }

    private VBox detailsCard() {
        GridPane grid = formGrid();
        grid.addRow(0, Ui.label("First name *", "form-label"), firstNameField);
        grid.addRow(1, Ui.label("Last name *", "form-label"), lastNameField);
        grid.addRow(2, Ui.label("Phone", "form-label"), phoneField);
        Button save = new Button("Save details");
        save.getStyleClass().add("primary");
        save.setOnAction(e -> saveDetails());
        VBox card = new VBox(10, Ui.label("Personal details", "card-title"), grid, detailsError, save);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox passwordCard() {
        GridPane grid = formGrid();
        grid.addRow(0, Ui.label("Current password", "form-label"), currentPasswordField);
        grid.addRow(1, Ui.label("New password", "form-label"), newPasswordField);
        grid.addRow(2, Ui.label("New password again", "form-label"), confirmPasswordField);
        Button change = new Button("Change password");
        change.getStyleClass().add("primary");
        change.setOnAction(e -> changePassword());
        VBox card = new VBox(10, Ui.label("Password", "card-title"), grid, passwordError, change);
        card.getStyleClass().add("card");
        return card;
    }

    private void saveDetails() {
        String phoneText = phoneField.getText() == null || phoneField.getText().isBlank()
                ? null : phoneField.getText().trim();
        try {
            customerService.updateCustomer(actor, new Customer(actor.customerId(),
                    firstNameField.getText().trim(), lastNameField.getText().trim(), phoneText));
            detailsError.setVisible(false);
            Ui.toast("Your details were saved");
        } catch (RuntimeException e) {
            detailsError.setText(e.getMessage());
            detailsError.setVisible(true);
        }
    }

    private void changePassword() {
        if (!newPasswordField.getText().equals(confirmPasswordField.getText())) {
            passwordError.setText("The two new passwords do not match.");
            passwordError.setVisible(true);
            return;
        }
        try {
            authService.changePassword(actor, currentPasswordField.getText(),
                    newPasswordField.getText());
            passwordError.setVisible(false);
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            Ui.toast("Password changed");
        } catch (RuntimeException e) {
            passwordError.setText(e.getMessage());
            passwordError.setVisible(true);
        }
    }

    private static GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(140);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().setAll(labels, fields);
        return grid;
    }

    private static Label hiddenErrorLabel() {
        Label label = Ui.label("", "form-error");
        label.managedProperty().bind(label.visibleProperty());
        label.setVisible(false);
        return label;
    }
}
