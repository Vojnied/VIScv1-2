package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.List;
import java.util.Locale;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

//Customer list and registration for administrators
class CustomersView implements View {

    private final CustomerService customerService;
    private final CatalogService catalogService;
    private final RentalService rentalService;
    private final User actor;

    private final VBox pane = new VBox();
    private final ObservableList<Customer> customers = FXCollections.observableArrayList();
    private final FilteredList<Customer> visibleCustomers = new FilteredList<>(customers);
    private final TableView<Customer> table = new TableView<>(visibleCustomers);
    private final TextField searchField = new TextField();
    private final TextField firstNameField = new TextField();
    private final TextField lastNameField = new TextField();
    private final TextField phoneField = new TextField();
    private final CheckBox rentRightAway = new CheckBox("Create a rental right after registering");
    private final Label formError = Ui.label("", "form-error");
    private final Label selectedName = Ui.label("", "card-title");
    private final Label selectedPhone = Ui.label("", "muted");
    private final Label countLabel = Ui.label("", "muted");

    private Runnable changeListener;

    CustomersView(User actor, CustomerService customerService, CatalogService catalogService,
                  RentalService rentalService) {
        this.actor = actor;
        this.customerService = customerService;
        this.catalogService = catalogService;
        this.rentalService = rentalService;
        buildTable();

        Button refresh = new Button("Refresh", Ui.icon(Ui.Icons.REFRESH, 16));
        refresh.setOnAction(e -> FxError.run(this::refresh));
        HBox header = Ui.header("Customers",
                "Register customers and handle rentals on their behalf.", refresh);

        searchField.textProperty().addListener((obs, old, text) -> {
            String query = text.trim().toLowerCase(Locale.ROOT);
            visibleCustomers.setPredicate(customer -> searchText(customer).contains(query));
            updateCount();
        });
        StackPane searchBox = Ui.searchField(searchField, "Search by name, phone or id");
        searchBox.setPrefWidth(320);
        HBox searchRow = new HBox(10, searchBox, Ui.spacer(), countLabel);
        searchRow.setAlignment(Pos.CENTER_LEFT);

        VBox listColumn = new VBox(10, searchRow, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(listColumn, Priority.ALWAYS);

        VBox sideColumn = new VBox(14, selectedCustomerCard(), registerCard());
        sideColumn.setPrefWidth(340);
        sideColumn.setMinWidth(340);

        HBox body = new HBox(16, listColumn, sideColumn);
        VBox.setVgrow(body, Priority.ALWAYS);
        pane.getStyleClass().add("page");
        pane.getChildren().addAll(header, body);
    }

    @Override
    public Node pane() {
        return pane;
    }

    @Override
    public void setOnChange(Runnable listener) {
        this.changeListener = listener;
    }

    @Override
    public void refresh() {
        Customer selected = table.getSelectionModel().getSelectedItem();
        customers.setAll(customerService.listCustomers(actor));
        if (selected != null) {
            selectCustomer(selected.id());
        }
        updateCount();
    }

    private VBox selectedCustomerCard() {
        Button rent = new Button("New rental", Ui.icon(Ui.Icons.CART, 16));
        rent.getStyleClass().add("primary");
        rent.setOnAction(e -> rentFor(table.getSelectionModel().getSelectedItem()));
        Button history = new Button("History", Ui.icon(Ui.Icons.HISTORY, 16));
        history.setOnAction(e -> new HistoryDialog(customerService, rentalService, actor,
                table.getSelectionModel().getSelectedItem()).showAndWait());
        Button edit = new Button("Edit", Ui.icon(Ui.Icons.EDIT, 16));
        edit.setOnAction(e -> {
            Customer selected = table.getSelectionModel().getSelectedItem();
            new CustomerDialog(customerService, actor, selected).showAndWait().ifPresent(saved -> {
                notifyDataChanged();
                selectCustomer(saved.id());
                Ui.toast("Customer " + Ui.fullName(saved) + " saved");
            });
        });
        HBox actions = new HBox(8, rent, history, edit);
        actions.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, customer) -> {
            selectedName.setText(customer == null ? "No customer selected" : Ui.fullName(customer));
            selectedPhone.setText(customer == null ? "Pick a customer in the list."
                    : "Customer #" + customer.id() + "  \u00b7  "
                    + (customer.phone() == null ? "no phone" : customer.phone()));
        });
        selectedName.setText("No customer selected");
        selectedPhone.setText("Pick a customer in the list.");

        VBox card = new VBox(8, Ui.section("Selected customer"), selectedName, selectedPhone, actions);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox registerCard() {
        firstNameField.setPromptText("Jan");
        lastNameField.setPromptText("Novak");
        phoneField.setPromptText("optional");
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.addRow(0, Ui.label("First name *", "form-label"), firstNameField);
        grid.addRow(1, Ui.label("Last name *", "form-label"), lastNameField);
        grid.addRow(2, Ui.label("Phone", "form-label"), phoneField);
        GridPane.setHgrow(firstNameField, Priority.ALWAYS);

        formError.managedProperty().bind(formError.visibleProperty());
        formError.setVisible(false);

        Button register = new Button("Register customer", Ui.icon(Ui.Icons.ADD, 16));
        register.getStyleClass().add("primary");
        register.setMaxWidth(Double.MAX_VALUE);
        register.setOnAction(e -> registerCustomer());

        VBox card = new VBox(10, Ui.label("Register customer", "card-title"), grid,
                rentRightAway, formError, register);
        card.getStyleClass().add("card");
        return card;
    }

    private void registerCustomer() {
        String phone = phoneField.getText();
        Customer saved;
        try {
            saved = customerService.registerCustomer(actor, new Customer(0,
                    firstNameField.getText().trim(), lastNameField.getText().trim(),
                    phone == null || phone.isBlank() ? null : phone.trim()));
        } catch (RuntimeException e) {
            formError.setText(e.getMessage());
            formError.setVisible(true);
            return;
        }
        formError.setVisible(false);
        firstNameField.clear();
        lastNameField.clear();
        phoneField.clear();
        notifyDataChanged();
        selectCustomer(saved.id());
        Ui.toast("Customer " + Ui.fullName(saved) + " registered (#" + saved.id() + ")");
        if (rentRightAway.isSelected()) {
            rentFor(saved);
        }
    }

    private void rentFor(Customer customer) {
        if (customer == null) {
            return;
        }
        RentDialog dialog = new RentDialog(rentalService, customerService, catalogService, actor, customer,
                List.of());
        dialog.showAndWait().ifPresent(this::afterRental);
    }

    private void afterRental(Rental rental) {
        notifyDataChanged();
        Ui.toast("Rental #" + rental.id() + " for " + Ui.fullName(rental.customer())
                + " created \u00b7 total " + Ui.money(rental.totalPrice()));
    }

    private void selectCustomer(int customerId) {
        visibleCustomers.stream().filter(customer -> customer.id() == customerId).findFirst()
                .ifPresent(customer -> {
                    table.getSelectionModel().select(customer);
                    table.scrollTo(customer);
                });
    }

    private void updateCount() {
        countLabel.setText(visibleCustomers.size() + " of " + customers.size() + " customers");
    }

    private static String searchText(Customer customer) {
        return (Ui.fullName(customer) + " " + (customer.phone() == null ? "" : customer.phone())
                + " #" + customer.id()).toLowerCase(Locale.ROOT);
    }

    private void notifyDataChanged() {
        if (changeListener != null) {
            changeListener.run();
        } else {
            FxError.run(this::refresh);
        }
    }

    private void buildTable() {
        TableColumn<Customer, Integer> idColumn = new TableColumn<>("#");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(60);
        TableColumn<Customer, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(row -> new SimpleStringProperty(Ui.fullName(row.getValue())));
        nameColumn.setPrefWidth(260);
        TableColumn<Customer, String> phoneColumn = new TableColumn<>("Phone");
        phoneColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().phone() == null ? "\u2014" : row.getValue().phone()));
        phoneColumn.setPrefWidth(200);
        table.getColumns().setAll(idColumn, nameColumn, phoneColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No customer matches"));
        table.setPadding(new Insets(2));
        table.setRowFactory(tableView -> {
            TableRow<Customer> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    rentFor(row.getItem());
                }
            });
            return row;
        });
    }
}
