package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.time.LocalDate;
import java.util.List;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Active rentals with their items, plus all rental actions: rent (dialog),
 * return item, cancel rental and customer history.
 */
class RentalsTab {

    private final CustomerService customerService;
    private final RentalService rentalService;
    private final CatalogService catalogService;
    private final User actor;
    private final BorderPane pane = new BorderPane();
    private final TableView<Rental> rentalsTable = new TableView<>();
    private final TableView<RentalItem> itemsTable = new TableView<>();

    private Runnable changeListener;

    RentalsTab(CustomerService customerService, RentalService rentalService,
            CatalogService catalogService, User actor) {
        this.customerService = customerService;
        this.rentalService = rentalService;
        this.catalogService = catalogService;
        this.actor = actor;
        buildRentalColumns();
        buildItemColumns();

        Button rentButton = new Button("Rent copies...");
        rentButton.setOnAction(e -> rentCopies());
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> FxError.run(this::refresh));
        Button historyButton = new Button(
                actor.isAdmin() ? "Customer history" : "My history");
        historyButton.setOnAction(e -> showHistory());
        HBox top = new HBox(10, rentButton, refreshButton, historyButton);
        top.setPadding(new Insets(10));
        top.setAlignment(Pos.BASELINE_LEFT);

        Button returnButton = new Button("Return selected item");
        returnButton.setOnAction(e -> returnSelected());
        Button cancelButton = new Button("Cancel selected rental");
        cancelButton.setOnAction(e -> cancelSelected());
        HBox actions = new HBox(10, new Label("Selected rental items:"),
                returnButton, cancelButton);
        actions.setPadding(new Insets(10));

        VBox detail = new VBox(4, actions, itemsTable);
        detail.setPadding(new Insets(0, 10, 10, 10));

        BorderPane center = new BorderPane();
        center.setTop(top);
        center.setLeft(rentalsTable);
        center.setBottom(detail);
        pane.setCenter(center);

        rentalsTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, rental) -> showItems(rental));
    }

    void setOnChange(Runnable listener) {
        this.changeListener = listener;
    }

    BorderPane pane() {
        return pane;
    }

    void refresh() {
        ObservableList<Rental> fresh = FXCollections.observableArrayList(
                rentalService.listActiveRentals(actor));
        rentalsTable.setItems(fresh);
        showItems(rentalsTable.getSelectionModel().getSelectedItem());
    }

    private void rentCopies() {
        RentDialog dialog = new RentDialog(rentalService, customerService,
                catalogService, actor);
        dialog.show();
    }

    private void returnSelected() {
        RentalItem selected = itemsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FxError.show("Select an item of the chosen rental first.");
            return;
        }
        RentalItem returned = FxError.call(() -> rentalService.returnItem(actor, selected.id()));
        if (returned != null) {
            afterMutation();
        }
    }

    private void cancelSelected() {
        Rental selected = rentalsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FxError.show("Select a rental to cancel first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel rental #" + selected.id() + "? Open items are released "
                        + "and the copies become rentable again.");
        confirm.setHeaderText("Cancel rental #" + selected.id() + " ("
                + selected.customer().firstName() + " "
                + selected.customer().lastName() + ")");
        java.util.Optional<ButtonType> answer = confirm.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return;
        }
        Boolean cancelled = FxError.call(() -> {
            rentalService.cancelRental(actor, selected.id());
            return Boolean.TRUE;
        });
        if (cancelled != null) {
            afterMutation();
        }
    }

    private void showHistory() {
        HistoryDialog dialog = new HistoryDialog(customerService, rentalService, actor);
        dialog.show();
    }

    private void showItems(Rental rental) {
        if (rental == null) {
            itemsTable.setItems(FXCollections.emptyObservableList());
        } else {
            itemsTable.setItems(FXCollections.observableArrayList(rental.items()));
        }
    }

    private void afterMutation() {
        if (changeListener != null) {
            changeListener.run();
        }
    }

    private void buildRentalColumns() {
        TableColumn<Rental, Integer> idColumn = new TableColumn<>("Id");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(50);
        TableColumn<Rental, String> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.valueOf(row.getValue().rentalDate())));
        dateColumn.setPrefWidth(110);
        TableColumn<Rental, String> customerColumn = new TableColumn<>("Customer");
        customerColumn.setCellValueFactory(row -> new SimpleStringProperty(
                "#" + row.getValue().customer().id() + " "
                        + row.getValue().customer().firstName() + " "
                        + row.getValue().customer().lastName()));
        customerColumn.setPrefWidth(190);
        TableColumn<Rental, String> employeeColumn = new TableColumn<>("Employee");
        employeeColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().employee().firstName() + " "
                        + row.getValue().employee().lastName()
                        + " (" + row.getValue().branch().name() + ")"));
        employeeColumn.setPrefWidth(200);
        TableColumn<Rental, Integer> itemsColumn = new TableColumn<>("Items");
        itemsColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(
                row.getValue().items().size()));
        itemsColumn.setPrefWidth(60);
        TableColumn<Rental, String> totalColumn = new TableColumn<>("Total price");
        totalColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().totalPrice().toPlainString()));
        totalColumn.setPrefWidth(90);
        rentalsTable.getColumns().setAll(idColumn, dateColumn, customerColumn,
                employeeColumn, itemsColumn, totalColumn);
        rentalsTable.setPlaceholder(new Label("No active rentals"));
    }

    private void buildItemColumns() {
        TableColumn<RentalItem, Integer> idColumn = new TableColumn<>("Item");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(60);
        TableColumn<RentalItem, String> copyColumn = new TableColumn<>("Copy");
        copyColumn.setCellValueFactory(row -> new SimpleStringProperty(
                "#" + row.getValue().copy().id() + " "
                        + row.getValue().copy().movie().title()
                        + " (" + row.getValue().copy().format().dbValue() + ")"));
        copyColumn.setPrefWidth(280);
        TableColumn<RentalItem, String> priceColumn = new TableColumn<>("Price");
        priceColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().price().toPlainString()));
        priceColumn.setPrefWidth(80);
        TableColumn<RentalItem, String> dueColumn = new TableColumn<>("Due date");
        dueColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.valueOf(row.getValue().dueDate())));
        dueColumn.setPrefWidth(110);
        TableColumn<RentalItem, String> returnedColumn = new TableColumn<>("Returned");
        returnedColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().returnDate() == null ? "-"
                        : String.valueOf(row.getValue().returnDate())));
        returnedColumn.setPrefWidth(110);
        TableColumn<RentalItem, String> overdueColumn = new TableColumn<>("Overdue");
        overdueColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().returnDate() == null && row.getValue().isOverdue(
                        LocalDate.now()) ? "OVERDUE" : ""));
        overdueColumn.setPrefWidth(80);
        itemsTable.getColumns().setAll(idColumn, copyColumn, priceColumn, dueColumn,
                returnedColumn, overdueColumn);
        itemsTable.setPlaceholder(new Label("#"));
    }
}
