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
import java.util.function.Function;

import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Active rentals (all of them for an administrator, the user's own for a
 * customer) with summary tiles, search and an overdue filter; the items of
 * the selected rental can be returned one by one, or the whole rental can be
 * cancelled. Overdue rentals and items are highlighted.
 */
class RentalsView implements View {

    private static final PseudoClass OVERDUE = PseudoClass.getPseudoClass("overdue");
    private static final PseudoClass MUTED = PseudoClass.getPseudoClass("muted");

    private final CustomerService customerService;
    private final RentalService rentalService;
    private final CatalogService catalogService;
    private final User actor;

    private final VBox pane = new VBox();
    private final ObservableList<Rental> rentals = FXCollections.observableArrayList();
    private final FilteredList<Rental> filtered = new FilteredList<>(rentals);
    private final TableView<Rental> rentalsTable = new TableView<>(filtered);
    private final TableView<RentalItem> itemsTable = new TableView<>();
    private final TextField search = new TextField();
    private final CheckBox overdueOnly = new CheckBox("Overdue only");
    private final Label countLabel = Ui.label("", "muted");
    private final Label itemsTitle = Ui.label("", "card-title");
    private final Label statActive = Ui.label("0", "stat-value");
    private final Label statOpen = Ui.label("0", "stat-value");
    private final Label statOverdue = Ui.label("0", "stat-value");
    private final Label statValue = Ui.label("0.00", "stat-value");
    private final VBox overdueTile = stat(statOverdue, "Overdue items");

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

        HBox stats = new HBox(12,
                stat(statActive, "Active rentals"),
                stat(statOpen, "Items out"),
                overdueTile,
                stat(statValue, "Value of active rentals"));
        ((VBox) stats.getChildren().get(3)).getStyleClass().add("stat-accent");

        search.textProperty().addListener((obs, old, text) -> applyFilter());
        overdueOnly.selectedProperty().addListener((obs, old, value) -> applyFilter());
        Node searchBox = Ui.searchField(search, actor.isAdmin()
                ? "Search by customer, movie or rental #" : "Search by movie or rental #");
        ((javafx.scene.layout.Region) searchBox).setPrefWidth(320);
        HBox filters = new HBox(12, searchBox, overdueOnly, Ui.spacer(), countLabel);
        filters.setAlignment(Pos.CENTER_LEFT);

        Button returnButton = new Button("Return item", Ui.icon(Ui.Icons.UNDO, 16));
        returnButton.getStyleClass().add("primary");
        returnButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            RentalItem item = itemsTable.getSelectionModel().getSelectedItem();
            return item == null || item.isReturned();
        }, itemsTable.getSelectionModel().selectedItemProperty()));
        returnButton.setOnAction(e -> returnSelected());
        Button cancelButton = new Button("Cancel rental", Ui.icon(Ui.Icons.CLOSE, 16));
        cancelButton.getStyleClass().add("danger");
        cancelButton.disableProperty().bind(
                rentalsTable.getSelectionModel().selectedItemProperty().isNull());
        cancelButton.setOnAction(e -> cancelSelected());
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
        List<Rental> fresh = new ArrayList<>(rentalService.listActiveRentals(actor));
        fresh.sort(Comparator.comparing(this::nextDue));
        rentals.setAll(fresh);
        updateStats();
        applyFilter();
        if (selected != null) {
            filtered.stream().filter(r -> r.id() == selected.id()).findFirst()
                    .ifPresent(r -> rentalsTable.getSelectionModel().select(r));
        }
        showItems(rentalsTable.getSelectionModel().getSelectedItem());
    }

    private void updateStats() {
        long open = rentals.stream().flatMap(r -> r.items().stream())
                .filter(i -> !i.isReturned()).count();
        long overdue = rentals.stream().flatMap(r -> r.items().stream())
                .filter(i -> i.isOverdue(today)).count();
        BigDecimal value = rentals.stream().map(Rental::totalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        statActive.setText(String.valueOf(rentals.size()));
        statOpen.setText(String.valueOf(open));
        statOverdue.setText(String.valueOf(overdue));
        statValue.setText(Ui.money(value));
        overdueTile.getStyleClass().remove("stat-danger");
        if (overdue > 0) {
            overdueTile.getStyleClass().add("stat-danger");
        }
    }

    private void applyFilter() {
        String needle = search.getText() == null ? ""
                : search.getText().trim().toLowerCase(Locale.ROOT);
        filtered.setPredicate(r -> (!overdueOnly.isSelected() || isOverdue(r))
                && searchText(r).contains(needle));
        countLabel.setText(filtered.size() + " of " + rentals.size() + " rentals");
    }

    private String searchText(Rental rental) {
        StringBuilder text = new StringBuilder("#" + rental.id() + " ");
        if (actor.isAdmin()) {
            text.append(Ui.fullName(rental.customer())).append(' ');
        }
        rental.items().forEach(i -> text.append(i.copy().movie().title()).append(' '));
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private boolean isOverdue(Rental rental) {
        return rental.items().stream().anyMatch(i -> i.isOverdue(today));
    }

    private LocalDate nextDue(Rental rental) {
        return rental.items().stream().filter(i -> !i.isReturned())
                .map(RentalItem::dueDate).min(Comparator.naturalOrder())
                .orElse(LocalDate.MAX);
    }

    private void rentCopies() {
        RentDialog dialog = new RentDialog(rentalService, customerService, catalogService,
                actor, null, List.of());
        dialog.showAndWait().ifPresent(rental -> {
            afterMutation();
            Ui.toast("Rental #" + rental.id() + " created \u00b7 total "
                    + Ui.money(rental.totalPrice()));
        });
    }

    private void returnSelected() {
        Rental rental = rentalsTable.getSelectionModel().getSelectedItem();
        RentalItem selected = itemsTable.getSelectionModel().getSelectedItem();
        if (rental == null || selected == null) {
            return;
        }
        boolean damaged = false;
        if (actor.isAdmin()) {
            java.util.Optional<Boolean> answer = askCondition(selected);
            if (answer.isEmpty()) {
                return;
            }
            damaged = answer.get();
        }
        boolean markDamaged = damaged;
        RentalItem returned = FxError.call(() ->
                rentalService.returnItem(actor, selected.id(), markDamaged));
        if (returned == null) {
            return;
        }
        long stillOpen = rental.items().stream()
                .filter(i -> !i.isReturned() && i.id() != selected.id()).count();
        afterMutation();
        if (markDamaged) {
            Ui.toast("\u201c" + selected.copy().movie().title() + "\u201d returned \u00b7 copy #"
                    + selected.copy().id() + " marked Damaged");
            return;
        }
        Ui.toast(stillOpen == 0
                ? "\u201c" + selected.copy().movie().title() + "\u201d returned \u00b7 rental #"
                + rental.id() + " completed"
                : "\u201c" + selected.copy().movie().title() + "\u201d returned");
    }

    /**
     * Staff check of the returned copy: empty when the return was cancelled,
     * otherwise whether the copy came back damaged.
     */
    private java.util.Optional<Boolean> askCondition(RentalItem item) {
        javafx.scene.control.Dialog<Boolean> dialog = Ui.prepare(new javafx.scene.control.Dialog<>());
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
        javafx.scene.control.ButtonType ok = new javafx.scene.control.ButtonType("Return item",
                javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, javafx.scene.control.ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ok ? damaged.isSelected() : null);
        return dialog.showAndWait();
    }

    private void cancelSelected() {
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
            afterMutation();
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

    private void afterMutation() {
        if (changeListener != null) {
            changeListener.run();
        } else {
            FxError.run(this::refresh);
        }
    }

    private static VBox stat(Label value, String caption) {
        VBox tile = new VBox(2, value, Ui.label(caption, "stat-label"));
        tile.getStyleClass().add("stat");
        return tile;
    }

    private void buildRentalColumns() {
        List<TableColumn<Rental, ?>> columns = new ArrayList<>();
        columns.add(Columns.text("#", 55, r -> String.valueOf(r.id())));
        if (actor.isAdmin()) {
            columns.add(Columns.text("Customer", 190, r -> Ui.customerText(r.customer())));
        }
        columns.add(Columns.text("Rented", 100, r -> String.valueOf(r.rentalDate())));
        columns.add(Columns.text("Movies", 240, r -> r.items().stream()
                .map(i -> i.copy().movie().title())
                .reduce((a, b) -> a + ", " + b).orElse("\u2014")));
        columns.add(Columns.text("Items", 80, r -> {
            long open = r.items().stream().filter(i -> !i.isReturned()).count();
            return open + " / " + r.items().size() + " out";
        }));
        columns.add(Columns.text("Next due", 100, r -> {
            LocalDate due = nextDue(r);
            return due.equals(LocalDate.MAX) ? "\u2014" : String.valueOf(due);
        }));
        columns.add(Columns.text("Branch", 100, r -> r.branch().name()));
        columns.add(Columns.text("Total", 80, r -> Ui.money(r.totalPrice())));
        columns.add(Columns.node("Status", 100, r -> Ui.rentalStatusPill(r.status(), isOverdue(r))));
        rentalsTable.getColumns().setAll(columns);
        rentalsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        rentalsTable.setPlaceholder(new Label(actor.isAdmin()
                ? "No active rentals" : "You have no movies at home. Rent one in the catalog!"));
        rentalsTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Rental rental, boolean empty) {
                super.updateItem(rental, empty);
                pseudoClassStateChanged(OVERDUE, !empty && rental != null && isOverdue(rental));
            }
        });
    }

    private void buildItemColumns() {
        List<TableColumn<RentalItem, ?>> columns = new ArrayList<>();
        columns.add(Columns.text("Item", 60, i -> String.valueOf(i.id())));
        columns.add(Columns.text("Movie", 260, i -> i.copy().movie().title()));
        columns.add(Columns.text("Copy", 160, i -> i.copy().format().dbValue() + "  \u00b7  #"
                + i.copy().id() + " " + i.copy().branch().name()));
        columns.add(Columns.text("Price", 70, i -> Ui.money(i.price())));
        columns.add(Columns.text("Due", 100, i -> String.valueOf(i.dueDate())));
        columns.add(Columns.node("Status", 160, i -> Ui.itemStatusPill(i, today)));
        itemsTable.getColumns().setAll(columns);
        itemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        itemsTable.setRowFactory(tv -> new TableRow<>() {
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
