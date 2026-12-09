package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.Optional;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Customer list plus a register form. After a successful registration the
 * user can immediately rent copies for the new customer (same flow as the
 * console UI).
 */
class CustomersTab {

    private final CustomerService customers;
    private final CatalogService catalog;
    private final RentalService rentals;
    private final User actor;
    private final BorderPane pane = new BorderPane();
    private final TableView<Customer> table = new TableView<>();
    private final TextField firstNameField = new TextField();
    private final TextField lastNameField = new TextField();
    private final TextField phoneField = new TextField();

    private Runnable changeListener;

    CustomersTab(User actor, CustomerService customers, CatalogService catalog,
                 RentalService rentals) {
        this.actor = actor;
        this.customers = customers;
        this.catalog = catalog;
        this.rentals = rentals;
        buildTable();

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> FxError.run(this::refresh));
        HBox top = new HBox(20, new Label("Customers"), refreshButton);
        top.setPadding(new Insets(10));
        top.setAlignment(Pos.BASELINE_LEFT);

        BorderPane center = new BorderPane();
        center.setTop(top);
        center.setCenter(table);
        pane.setCenter(center);

        firstNameField.setPromptText("First name *");
        lastNameField.setPromptText("Last name *");
        phoneField.setPromptText("Phone (optional)");
        Button registerButton = new Button("Register customer");
        registerButton.setOnAction(e -> FxError.run(this::register));
        HBox form = new HBox(8, firstNameField, lastNameField, phoneField, registerButton);
        form.setPadding(new Insets(10));
        pane.setBottom(form);
    }

    void setOnChange(Runnable listener) {
        this.changeListener = listener;
    }

    BorderPane pane() {
        return pane;
    }

    void refresh() {
        ObservableList<Customer> fresh = FXCollections.observableArrayList(
                customers.listCustomers(actor));
        table.setItems(fresh);
    }

    private void register() {
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        String phone = phoneField.getText();
        Customer saved = customers.registerCustomer(actor,
                new Customer(0, firstName, lastName,
                        phone == null || phone.isBlank() ? null : phone));
        firstNameField.clear();
        lastNameField.clear();
        phoneField.clear();
        if (changeListener != null) {
            changeListener.run();
        }
        offerRenting(saved);
    }

    private void offerRenting(Customer saved) {
        Alert question = new Alert(Alert.AlertType.CONFIRMATION,
                "Rent copies for customer #" + saved.id() + " ("
                        + saved.firstName() + " " + saved.lastName() + ") now?");
        question.setHeaderText("Registered customer #" + saved.id());
        Optional<ButtonType> answer = question.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.OK) {
            RentDialog dialog = RentDialog.forCustomer(rentals, customers,
                    catalog, actor, saved);
            dialog.showAndWait();
        }
    }

    private void buildTable() {
        TableColumn<Customer, Integer> idColumn = new TableColumn<>("Id");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(50);
        TableColumn<Customer, String> firstColumn = new TableColumn<>("First name");
        firstColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().firstName()));
        firstColumn.setPrefWidth(170);
        TableColumn<Customer, String> lastColumn = new TableColumn<>("Last name");
        lastColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().lastName()));
        lastColumn.setPrefWidth(170);
        TableColumn<Customer, String> phoneColumn = new TableColumn<>("Phone");
        phoneColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().phone() == null ? "-" : row.getValue().phone()));
        phoneColumn.setPrefWidth(180);
        table.getColumns().setAll(idColumn, firstColumn, lastColumn, phoneColumn);
        table.setPlaceholder(new Label("No customers registered yet"));
    }
}
