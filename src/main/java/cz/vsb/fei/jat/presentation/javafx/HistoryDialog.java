package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Modal dialog showing the complete rental history (all statuses) of a
 * chosen customer. Rentals are loaded on "Load" into the history table.
 */
class HistoryDialog extends Dialog<Void> {

    private final User actor;

    HistoryDialog(CustomerService customerService, RentalService rentalService, User actor) {
        this.actor = actor;
        setTitle("Customer rental history");
        setHeaderText("Pick a customer and load the rental history.");

        ComboBox<Customer> customerBox = new ComboBox<>();
        customerBox.setPrefWidth(260);
        List<Customer> customerList = customerChoices(customerService);
        customerBox.setItems(FXCollections.observableArrayList(
                customerList == null ? List.of() : customerList));
        customerBox.setDisable(!actor.isAdmin());
        if (!actor.isAdmin() && customerList != null && !customerList.isEmpty()) {
            customerBox.getSelectionModel().selectFirst();
        }
        customerBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Customer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null
                        : "#" + item.id() + " " + item.firstName() + " " + item.lastName());
            }
        });
        customerBox.setPromptText("Customer");

        TableView<Rental> historyTable = new TableView<>();
        buildColumns(historyTable);
        historyTable.setPlaceholder(new Label("Load a customer to see the history"));
        historyTable.setPrefHeight(300);

        Button loadButton = new Button("Load");
        loadButton.disableProperty().bind(
                customerBox.getSelectionModel().selectedItemProperty().isNull());
        loadButton.setOnAction(e -> {
            Customer customer = customerBox.getSelectionModel().getSelectedItem();
            List<Rental> rentals = FxError.call(() ->
                    rentalService.rentalHistory(actor, customer.id()));
            historyTable.setItems(FXCollections.observableArrayList(rentals == null
                    ? List.of() : rentals));
        });

        HBox picker = new HBox(10, customerBox, loadButton);
        VBox form = new VBox(10, picker, historyTable);
        form.setPrefWidth(720);
        getDialogPane().getButtonTypes().addAll(ButtonType.CLOSE);
        getDialogPane().setContent(form);
        getDialogPane().setMinWidth(Region.USE_PREF_SIZE);
    }

    private List<Customer> customerChoices(CustomerService customerService) {
        if (actor.isAdmin()) {
            return FxError.call(() -> customerService.listCustomers(actor));
        }
        if (actor.customerId() == null) {
            return List.of();
        }
        Customer own = FxError.call(() ->
                customerService.getCustomer(actor, actor.customerId()));
        return own == null ? List.of() : List.of(own);
    }

    private static void buildColumns(TableView<Rental> table) {
        TableColumn<Rental, Integer> idColumn = new TableColumn<>("Id");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(50);
        TableColumn<Rental, String> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.valueOf(row.getValue().rentalDate())));
        dateColumn.setPrefWidth(110);
        TableColumn<Rental, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().status().name()));
        statusColumn.setPrefWidth(120);
        TableColumn<Rental, String> staffColumn = new TableColumn<>("Employee");
        staffColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().employee().firstName() + " "
                        + row.getValue().employee().lastName()));
        staffColumn.setPrefWidth(180);
        TableColumn<Rental, String> itemsColumn = new TableColumn<>("Items");
        itemsColumn.setCellValueFactory(row -> new SimpleStringProperty(itemsText(row.getValue())));
        itemsColumn.setPrefWidth(200);
        TableColumn<Rental, String> totalColumn = new TableColumn<>("Total price");
        totalColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().totalPrice().toPlainString()));
        totalColumn.setPrefWidth(90);
        table.getColumns().setAll(idColumn, dateColumn, statusColumn, staffColumn,
                itemsColumn, totalColumn);
    }

    private static String itemsText(Rental rental) {
        List<RentalItem> items = rental.items();
        if (items.isEmpty()) {
            return "-";
        }
        StringBuilder joined = new StringBuilder();
        for (RentalItem item : items) {
            if (joined.length() > 0) {
                joined.append(", ");
            }
            joined.append("#").append(item.id()).append(" ")
                    .append(item.copy().movie().title());
        }
        return joined.toString();
    }
}
