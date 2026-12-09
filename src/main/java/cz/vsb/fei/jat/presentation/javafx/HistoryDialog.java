package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

//All rentals of one customer
class HistoryDialog extends Dialog<Void> {

    private final User actor;
    private final RentalService rentalService;
    private final TableView<Rental> table = new TableView<>();
    private final Label summaryLabel = Ui.label("", "muted");
    private final LocalDate today;

    HistoryDialog(CustomerService customerService, RentalService rentalService, User actor,
                  Customer presetCustomer) {
        this.actor = actor;
        this.rentalService = rentalService;
        this.today = rentalService.today();
        Ui.styleDialog(this);
        setTitle("Rental history");
        setHeaderText(actor.isAdmin() ? "Customer rental history" : "My rental history");

        ComboBox<Customer> customerBox = new ComboBox<>();
        customerBox.setPrefWidth(300);
        Ui.textCells(customerBox, Ui::customerText);
        customerBox.setPromptText("Choose a customer");
        List<Customer> customerList = customerChoices(customerService);
        customerBox.setItems(FXCollections.observableArrayList(customerList));
        customerBox.setDisable(!actor.isAdmin());
        customerBox.valueProperty().addListener((obs, old, customer) -> loadHistory(customer));

        buildColumns();
        table.setPlaceholder(new Label(actor.isAdmin()
                ? "Choose a customer to see the history" : "No rentals yet"));
        table.setPrefHeight(340);

        HBox toolbar = new HBox(12, Ui.label("Customer", "form-label"), customerBox, Ui.spacer(),
                summaryLabel);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(12, toolbar, table);
        content.setPrefWidth(820);
        getDialogPane().setContent(content);
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Customer initialCustomer = presetCustomer;
        if (!actor.isAdmin() && !customerList.isEmpty()) {
            initialCustomer = customerList.get(0);
        }
        if (initialCustomer != null) {
            int initialId = initialCustomer.id();
            customerList.stream().filter(customer -> customer.id() == initialId).findFirst()
                    .ifPresent(customerBox::setValue);
        }
    }

    private void loadHistory(Customer customer) {
        if (customer == null) {
            table.getItems().clear();
            summaryLabel.setText("");
            return;
        }
        List<Rental> rentals = FxError.call(() ->
                rentalService.rentalHistory(actor, customer.id()));
        List<Rental> sorted = rentals == null ? List.of() : rentals.stream()
                .sorted(Comparator.comparing(Rental::rentalDate).thenComparing(Rental::id).reversed())
                .toList();
        table.setItems(FXCollections.observableArrayList(sorted));
        BigDecimal spent = sorted.stream()
                .filter(rental -> rental.status() != RentalStatus.CANCELLED)
                .map(Rental::totalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long itemCount = sorted.stream().mapToLong(rental -> rental.items().size()).sum();
        summaryLabel.setText(sorted.size() + (sorted.size() == 1 ? " rental" : " rentals")
                + "  \u00b7  " + itemCount + (itemCount == 1 ? " item" : " items") + "  \u00b7  spent "
                + Ui.money(spent));
    }

    private List<Customer> customerChoices(CustomerService customerService) {
        if (actor.isAdmin()) {
            List<Customer> customers = FxError.call(() -> customerService.listCustomers(actor));
            return customers == null ? List.of() : customers;
        }
        if (actor.customerId() == null) {
            return List.of();
        }
        Customer signedInCustomer = FxError.call(() ->
                customerService.getCustomer(actor, actor.customerId()));
        return signedInCustomer == null ? List.of() : List.of(signedInCustomer);
    }

    private void buildColumns() {
        TableColumn<Rental, Integer> idColumn = new TableColumn<>("#");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(55);
        TableColumn<Rental, String> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.valueOf(row.getValue().rentalDate())));
        dateColumn.setPrefWidth(100);
        TableColumn<Rental, Rental> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue()));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Rental rental, boolean empty) {
                super.updateItem(rental, empty);
                setGraphic(empty || rental == null ? null : Ui.rentalStatusPill(rental.status(),
                        rental.items().stream().anyMatch(item -> item.isOverdue(today))));
            }
        });
        statusColumn.setPrefWidth(110);
        TableColumn<Rental, String> branchColumn = new TableColumn<>("Branch");
        branchColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().branch().name()));
        branchColumn.setPrefWidth(90);
        TableColumn<Rental, String> itemsColumn = new TableColumn<>("Movies");
        itemsColumn.setCellValueFactory(row -> new SimpleStringProperty(itemsText(row.getValue())));
        itemsColumn.setPrefWidth(330);
        TableColumn<Rental, String> totalColumn = new TableColumn<>("Total");
        totalColumn.setCellValueFactory(row -> new SimpleStringProperty(
                Ui.money(row.getValue().totalPrice())));
        totalColumn.setPrefWidth(80);
        table.getColumns().setAll(idColumn, dateColumn, statusColumn, branchColumn,
                itemsColumn, totalColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private static String itemsText(Rental rental) {
        List<RentalItem> items = rental.items();
        if (items.isEmpty()) {
            return "\u2014";
        }
        return items.stream()
                .map(item -> item.copy().movie().title() + " (" + item.copy().format().dbValue() + ")")
                .collect(Collectors.joining(", "));
    }
}
