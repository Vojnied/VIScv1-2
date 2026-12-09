package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

//Active rentals and their items
class RentalsView implements View {

    private static final PseudoClass OVERDUE = PseudoClass.getPseudoClass("overdue");
    private static final PseudoClass MUTED = PseudoClass.getPseudoClass("muted");

    private final CustomerService customerService;
    private final RentalService rentalService;
    private final CatalogService catalogService;
    private final User actor;

    private final VBox pane = new VBox();
    private final ObservableList<Rental> rentals = FXCollections.observableArrayList();
    private final FilteredList<Rental> visibleRentals = new FilteredList<>(rentals);
    private final TableView<Rental> rentalsTable = new TableView<>(visibleRentals);
    private final TableView<RentalItem> itemsTable = new TableView<>();
    private final TextField searchField = new TextField();
    private final CheckBox overdueOnly = new CheckBox("Overdue only");
    private final Label countLabel = Ui.label("", "muted");
    private final Label itemsTitle = Ui.label("", "card-title");
    private final Label statActive = Ui.label("0", "stat-value");
    private final Label statItemsOut = Ui.label("0", "stat-value");
    private final Label statOverdue = Ui.label("0", "stat-value");
    private final Label statTotalValue = Ui.label("0.00", "stat-value");
    private final VBox overdueTile = statTile(statOverdue, "Overdue items");

    private LocalDate today = LocalDate.now();
    private Runnable changeListener;

    RentalsView(CustomerService customerService, RentalService rentalService,
                CatalogService catalogService, User actor) {
        this.customerService = customerService;
        this.rentalService = rentalService;
        this.catalogService = catalogService;
        this.actor = actor;
        buildRentalColumns();
        buildItemColumns();

        Button refresh = new Button("Refresh", Ui.icon(Ui.Icons.REFRESH, 16));
        refresh.setOnAction(e -> FxError.run(this::refresh));
        Button history = new Button(actor.isAdmin() ? "Customer history" : "My history",
                Ui.icon(Ui.Icons.HISTORY, 16));
        history.setOnAction(e -> new HistoryDialog(customerService, rentalService, actor,
                Optional.ofNullable(rentalsTable.getSelectionModel().getSelectedItem())
                        .map(Rental::customer).orElse(null)).showAndWait());
        Button rent = new Button("New rental", Ui.icon(Ui.Icons.CART, 16));
        rent.getStyleClass().add("primary");
        rent.setOnAction(e -> rentCopies());
        HBox header = Ui.header(actor.isAdmin() ? "Rentals" : "My rentals",
                actor.isAdmin() ? "Active rentals of all customers. Return items or cancel a rental."
                        : "Movies you have at home right now and when they are due back.",
                refresh, history, rent);

        VBox totalValueTile = statTile(statTotalValue, "Value of active rentals");
        totalValueTile.getStyleClass().add("stat-accent");
        HBox stats = new HBox(12,
                statTile(statActive, "Active rentals"),
                statTile(statItemsOut, "Items out"),
                overdueTile,
                totalValueTile);

        searchField.textProperty().addListener((obs, old, text) -> applyFilter());
        overdueOnly.selectedProperty().addListener((obs, old, value) -> applyFilter());
        StackPane searchBox = Ui.searchField(searchField, actor.isAdmin()
                ? "Search by customer, movie or rental #" : "Search by movie or rental #");
        searchBox.setPrefWidth(320);
        HBox filters = new HBox(12, searchBox, overdueOnly, Ui.spacer(), countLabel);
        filters.setAlignment(Pos.CENTER_LEFT);

        Button returnButton = new Button("Return item", Ui.icon(Ui.Icons.UNDO, 16));
        returnButton.getStyleClass().add("primary");
        returnButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            RentalItem item = itemsTable.getSelectionModel().getSelectedItem();
            return item == null || item.isReturned();
        }, itemsTable.getSelectionModel().selectedItemProperty()));
        returnButton.setOnAction(e -> returnSelectedItem());
        Button cancelButton = new Button("Cancel rental", Ui.icon(Ui.Icons.CLOSE, 16));
        cancelButton.getStyleClass().add("danger");
        cancelButton.disableProperty().bind(
                rentalsTable.getSelectionModel().selectedItemProperty().isNull());
        cancelButton.setOnAction(e -> cancelSelectedRental());
        HBox itemsHeader = new HBox(10, itemsTitle, Ui.spacer(), returnButton, cancelButton);
        itemsHeader.setAlignment(Pos.CENTER_LEFT);
        itemsTable.setPrefHeight(190);
        itemsTable.setMinHeight(150);
        VBox itemsCard = new VBox(10, itemsHeader, itemsTable);
        itemsCard.getStyleClass().add("card");

        VBox.setVgrow(rentalsTable, Priority.ALWAYS);
        pane.getStyleClass().add("page");
        pane.getChildren().addAll(header, stats, filters, rentalsTable, itemsCard);

        rentalsTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, rental) -> showItems(rental));
        showItems(null);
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
        today = rentalService.today();
        Rental selected = rentalsTable.getSelectionModel().getSelectedItem();
        List<Rental> loaded = new ArrayList<>(rentalService.listActiveRentals(actor));
        loaded.sort(Comparator.comparing(this::nextDue));
        rentals.setAll(loaded);
        updateStats();
        applyFilter();
        if (selected != null) {
            visibleRentals.stream().filter(rental -> rental.id() == selected.id()).findFirst()
                    .ifPresent(rental -> rentalsTable.getSelectionModel().select(rental));
        }
        showItems(rentalsTable.getSelectionModel().getSelectedItem());
    }

    private void updateStats() {
        long itemsOut = rentals.stream().flatMap(rental -> rental.items().stream())
                .filter(item -> !item.isReturned()).count();
        long overdue = rentals.stream().flatMap(rental -> rental.items().stream())
                .filter(item -> item.isOverdue(today)).count();
        BigDecimal totalValue = rentals.stream().map(Rental::totalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        statActive.setText(String.valueOf(rentals.size()));
        statItemsOut.setText(String.valueOf(itemsOut));
        statOverdue.setText(String.valueOf(overdue));
        statTotalValue.setText(Ui.money(totalValue));
        overdueTile.getStyleClass().remove("stat-danger");
        if (overdue > 0) {
            overdueTile.getStyleClass().add("stat-danger");
        }
    }

    private void applyFilter() {
        String query = searchField.getText() == null ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        visibleRentals.setPredicate(rental -> (!overdueOnly.isSelected() || isOverdue(rental))
                && searchText(rental).contains(query));
        countLabel.setText(visibleRentals.size() + " of " + rentals.size() + " rentals");
    }

    private String searchText(Rental rental) {
        StringBuilder text = new StringBuilder("#" + rental.id() + " ");
        if (actor.isAdmin()) {
            text.append(Ui.fullName(rental.customer())).append(' ');
        }
        rental.items().forEach(item -> text.append(item.copy().movie().title()).append(' '));
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private boolean isOverdue(Rental rental) {
        return rental.items().stream().anyMatch(item -> item.isOverdue(today));
    }

    private LocalDate nextDue(Rental rental) {
        return rental.items().stream().filter(item -> !item.isReturned())
                .map(RentalItem::dueDate).min(Comparator.naturalOrder())
                .orElse(LocalDate.MAX);
    }

    private void rentCopies() {
        RentDialog dialog = new RentDialog(rentalService, customerService, catalogService,
                actor, null, List.of());
        dialog.showAndWait().ifPresent(rental -> {
            notifyDataChanged();
            Ui.toast("Rental #" + rental.id() + " created \u00b7 total "
                    + Ui.money(rental.totalPrice()));
        });
    }

    private void returnSelectedItem() {
        Rental rental = rentalsTable.getSelectionModel().getSelectedItem();
        RentalItem selectedItem = itemsTable.getSelectionModel().getSelectedItem();
        if (rental == null || selectedItem == null) {
            return;
        }
        boolean damaged = false;
        if (actor.isAdmin()) {
            Optional<Boolean> answer = askIfDamaged(selectedItem);
            if (answer.isEmpty()) {
                return;
            }
            damaged = answer.get();
        }
        boolean markDamaged = damaged;
        RentalItem returned = FxError.call(() ->
                rentalService.returnItem(actor, selectedItem.id(), markDamaged));
        if (returned == null) {
            return;
        }
        long itemsStillOut = rental.items().stream()
                .filter(item -> !item.isReturned() && item.id() != selectedItem.id()).count();
        notifyDataChanged();
        if (markDamaged) {
            Ui.toast("\u201c" + selectedItem.copy().movie().title() + "\u201d returned \u00b7 copy #"
                    + selectedItem.copy().id() + " marked Damaged");
            return;
        }
        String title = selectedItem.copy().movie().title();
        Ui.toast(itemsStillOut == 0
                ? "\u201c" + title + "\u201d returned \u00b7 rental #" + rental.id() + " completed"
                : "\u201c" + title + "\u201d returned");
    }

    private Optional<Boolean> askIfDamaged(RentalItem item) {
        Dialog<Boolean> dialog = Ui.styleDialog(new Dialog<>());
        dialog.setTitle("Return item");
        dialog.setHeaderText("Return \u201c" + item.copy().movie().title() + "\u201d ("
                + item.copy().format().dbValue() + ", copy #" + item.copy().id() + ")");
        CheckBox damaged = new CheckBox("The copy is damaged");
        Label hint = Ui.label("A damaged copy is taken out of circulation until it is repaired"
                + " in the catalog.", "hint");
        hint.setWrapText(true);
        VBox content = new VBox(10, Ui.itemStatusPill(item, today), damaged, hint);
        content.setPrefWidth(380);
        dialog.getDialogPane().setContent(content);
        ButtonType returnType = new ButtonType("Return item", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(returnType, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == returnType ? damaged.isSelected() : null);
        return dialog.showAndWait();
    }

    private void cancelSelectedRental() {
        Rental selected = rentalsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        boolean confirmed = FxError.confirm(
                "Cancel rental #" + selected.id() + " of " + Ui.fullName(selected.customer()) + "?",
                "Items that were not returned yet are released and their copies become "
                        + "rentable again. Returned items stay in the history.",
                "Cancel rental");
        if (!confirmed) {
            return;
        }
        Boolean cancelled = FxError.call(() -> {
            rentalService.cancelRental(actor, selected.id());
            return Boolean.TRUE;
        });
        if (cancelled != null) {
            notifyDataChanged();
            Ui.toast("Rental #" + selected.id() + " cancelled");
        }
    }

    private void showItems(Rental rental) {
        if (rental == null) {
            itemsTitle.setText("Rental items");
            itemsTable.setItems(FXCollections.emptyObservableList());
            itemsTable.setPlaceholder(new Label("Select a rental above to see its items"));
        } else {
            itemsTitle.setText("Items of rental #" + rental.id()
                    + (actor.isAdmin() ? "  \u00b7  " + Ui.fullName(rental.customer()) : ""));
            itemsTable.setItems(FXCollections.observableArrayList(rental.items()));
            itemsTable.setPlaceholder(new Label("This rental has no items"));
        }
    }

    private void notifyDataChanged() {
        if (changeListener != null) {
            changeListener.run();
        } else {
            FxError.run(this::refresh);
        }
    }

    private static VBox statTile(Label value, String caption) {
        VBox tile = new VBox(2, value, Ui.label(caption, "stat-label"));
        tile.getStyleClass().add("stat");
        return tile;
    }

    private void buildRentalColumns() {
        List<TableColumn<Rental, ?>> columns = new ArrayList<>();
        columns.add(Columns.text("#", 55, rental -> String.valueOf(rental.id())));
        if (actor.isAdmin()) {
            columns.add(Columns.text("Customer", 190, rental -> Ui.customerText(rental.customer())));
        }
        columns.add(Columns.text("Rented", 100, rental -> String.valueOf(rental.rentalDate())));
        columns.add(Columns.text("Movies", 240, rental -> rental.items().stream()
                .map(item -> item.copy().movie().title())
                .reduce((first, second) -> first + ", " + second).orElse("\u2014")));
        columns.add(Columns.text("Items", 80, rental -> {
            long itemsOut = rental.items().stream().filter(item -> !item.isReturned()).count();
            return itemsOut + " / " + rental.items().size() + " out";
        }));
        columns.add(Columns.text("Next due", 100, rental -> {
            LocalDate due = nextDue(rental);
            return due.equals(LocalDate.MAX) ? "\u2014" : String.valueOf(due);
        }));
        columns.add(Columns.text("Branch", 100, rental -> rental.branch().name()));
        columns.add(Columns.text("Total", 80, rental -> Ui.money(rental.totalPrice())));
        columns.add(Columns.node("Status", 100, rental -> Ui.rentalStatusPill(rental.status(), isOverdue(rental))));
        rentalsTable.getColumns().setAll(columns);
        rentalsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        rentalsTable.setPlaceholder(new Label(actor.isAdmin()
                ? "No active rentals" : "You have no movies at home. Rent one in the catalog!"));
        rentalsTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(Rental rental, boolean empty) {
                super.updateItem(rental, empty);
                pseudoClassStateChanged(OVERDUE, !empty && rental != null && isOverdue(rental));
            }
        });
    }

    private void buildItemColumns() {
        List<TableColumn<RentalItem, ?>> columns = new ArrayList<>();
        columns.add(Columns.text("Item", 60, item -> String.valueOf(item.id())));
        columns.add(Columns.text("Movie", 260, item -> item.copy().movie().title()));
        columns.add(Columns.text("Copy", 160, item -> item.copy().format().dbValue() + "  \u00b7  #"
                + item.copy().id() + " " + item.copy().branch().name()));
        columns.add(Columns.text("Price", 70, item -> Ui.money(item.price())));
        columns.add(Columns.text("Due", 100, item -> String.valueOf(item.dueDate())));
        columns.add(Columns.node("Status", 160, item -> Ui.itemStatusPill(item, today)));
        itemsTable.getColumns().setAll(columns);
        itemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        itemsTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(RentalItem item, boolean empty) {
                super.updateItem(item, empty);
                boolean filled = !empty && item != null;
                pseudoClassStateChanged(OVERDUE, filled && item.isOverdue(today));
                pseudoClassStateChanged(MUTED, filled && item.isReturned());
            }
        });
    }
}
