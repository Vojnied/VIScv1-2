package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.CopyStatus;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.MovieSummary;
import cz.vsb.fei.jat.domain.PriceList;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Modal dialog for creating a rental from the rentable copies (good condition
 * and not rented out).
 * <ul>
 *   <li>An administrator picks the customer and the employee who processes
 *   the rental ({@link RentalService#rent}).</li>
 *   <li>A customer rents for themself and only picks the branch where the
 *   copies are picked up; the list shows only that branch's copies
 *   ({@link RentalService#rentAtBranch}).</li>
 * </ul>
 * Errors are shown inline and keep the dialog open; on success the dialog
 * returns the created rental.
 */
class RentDialog extends Dialog<Rental> {

    private final RentalService rentals;
    private final User actor;
    private final ComboBox<Customer> customerBox = new ComboBox<>();
    private final ComboBox<Employee> employeeBox = new ComboBox<>();
    private final ComboBox<RentalBranch> branchBox = new ComboBox<>();
    private final TextField search = new TextField();
    private final ObservableList<CopyRow> rows = FXCollections.observableArrayList();
    private final FilteredList<CopyRow> visibleRows = new FilteredList<>(rows);
    private final Label summary = Ui.label("", "muted");
    private final Label error = Ui.label("", "form-error");
    private final Label placeholder = Ui.label("", "muted");

    /**
     * @param presetCustomer customer to preselect (administrator only), or null
     * @param preselectedCopyIds copies to tick when the dialog opens
     */
    RentDialog(RentalService rentals, CustomerService customers, CatalogService catalog,
               User actor, Customer presetCustomer, List<Integer> preselectedCopyIds) {
        this.rentals = rentals;
        this.actor = actor;
        Ui.prepare(this);
        setTitle("New rental");
        setHeaderText(actor.isAdmin() ? "Create a rental" : "Rent movies");

        loadRows(catalog, preselectedCopyIds);

        GridPane who = new GridPane();
        who.setHgap(14);
        who.setVgap(8);
        if (actor.isAdmin()) {
            List<Customer> customerList = FxError.call(() -> customers.listCustomers(actor));
            customerBox.setItems(FXCollections.observableArrayList(
                    customerList == null ? List.of() : customerList));
            Ui.textCells(customerBox, Ui::customerText);
            customerBox.setPromptText("Choose a customer");
            if (presetCustomer != null) {
                customerBox.getItems().stream().filter(c -> c.id() == presetCustomer.id())
                        .findFirst().ifPresent(customerBox::setValue);
            }
            List<Employee> employeeList = FxError.call(rentals::listEmployees);
            employeeBox.setItems(FXCollections.observableArrayList(
                    employeeList == null ? List.of() : employeeList));
            Ui.textCells(employeeBox, Ui::employeeText);
            employeeBox.setPromptText("Processed by");
            // an account linked to an employee always processes rentals as that employee
            if (actor.employeeId() != null) {
                employeeBox.getItems().stream().filter(e -> e.id() == actor.employeeId())
                        .findFirst().ifPresent(employeeBox::setValue);
                employeeBox.setDisable(true);
            }
            customerBox.setMaxWidth(Double.MAX_VALUE);
            employeeBox.setMaxWidth(Double.MAX_VALUE);
            who.addRow(0, Ui.label("Customer", "form-label"), customerBox);
            who.addRow(1, Ui.label("Employee", "form-label"), employeeBox);
            GridPane.setHgrow(customerBox, Priority.ALWAYS);
        } else {
            Customer own = actor.customerId() == null ? null
                    : FxError.call(() -> customers.getCustomer(actor, actor.customerId()));
            List<RentalBranch> branches = FxError.call(rentals::listBranches);
            branchBox.setItems(FXCollections.observableArrayList(
                    branches == null ? List.of() : branches));
            Ui.textCells(branchBox, b -> b.name() + "  \u00b7  " + b.address());
            branchBox.setMaxWidth(Double.MAX_VALUE);
            branchBox.valueProperty().addListener((obs, old, branch) -> {
                // copies of other branches cannot be part of this rental
                rows.stream().filter(r -> branch == null
                                || r.status.copy().branch().id() != branch.id())
                        .forEach(r -> r.selected.set(false));
                updateFilter();
            });
            preselectBranch(preselectedCopyIds);
            who.addRow(0, Ui.label("Customer", "form-label"),
                    new Label(own == null ? "-" : Ui.fullName(own)));
            who.addRow(1, Ui.label("Pick-up branch", "form-label"), branchBox);
            GridPane.setHgrow(branchBox, Priority.ALWAYS);
        }

        ListView<CopyRow> copyList = new ListView<>(visibleRows);
        copyList.setCellFactory(lv -> new CopyCell());
        copyList.setPrefHeight(300);
        copyList.setPlaceholder(placeholder);
        search.textProperty().addListener((obs, old, text) -> updateFilter());
        updateFilter();

        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        updateSummary();

        HBox summaryRow = new HBox(10, summary);
        summaryRow.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(12, who,
                Ui.section("Rentable copies"),
                Ui.searchField(search, "Filter by title, format or branch"),
                copyList, summaryRow, error);
        content.setPrefWidth(620);
        getDialogPane().setContent(content);

        ButtonType rent = new ButtonType("Rent", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(rent, ButtonType.CANCEL);
        Button rentButton = (Button) getDialogPane().lookupButton(rent);
        rentButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                setResult(createRental());
            } catch (RuntimeException e) {
                error.setText(e.getMessage());
                error.setVisible(true);
                event.consume();
            }
        });
        // Keep the Rental stored by the button filter instead of letting
        // JavaFX cast the clicked ButtonType to Rental.
        setResultConverter(buttonType -> buttonType == rent ? getResult() : null);
    }

    private Rental createRental() {
        List<Integer> copyIds = rows.stream().filter(CopyRow::isSelected)
                .map(r -> r.status.copy().id()).toList();
        if (actor.isAdmin()) {
            Customer customer = customerBox.getValue();
            Employee employee = employeeBox.getValue();
            if (customer == null || employee == null) {
                throw new IllegalArgumentException("Choose a customer and an employee first.");
            }
            if (copyIds.isEmpty()) {
                throw new IllegalArgumentException("Select at least one copy.");
            }
            return rentals.rent(actor, customer.id(), employee.id(), copyIds);
        }
        RentalBranch branch = branchBox.getValue();
        if (branch == null) {
            throw new IllegalArgumentException("Choose the branch where you pick the copies up.");
        }
        if (copyIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one copy.");
        }
        if (actor.customerId() == null) {
            throw new IllegalArgumentException("This account is not linked to a customer.");
        }
        return rentals.rentAtBranch(actor, actor.customerId(), branch.id(), copyIds);
    }

    private void loadRows(CatalogService catalog, List<Integer> preselected) {
        List<MovieSummary> movies = FxError.call(catalog::listCatalog);
        if (movies == null) {
            return;
        }
        for (MovieSummary movie : movies) {
            for (CopyStatus status : movie.availableCopies()) {
                CopyRow row = new CopyRow(movie, status);
                row.selected.set(preselected.contains(status.copy().id()));
                row.selected.addListener((obs, old, value) -> updateSummary());
                rows.add(row);
            }
        }
    }

    private void preselectBranch(List<Integer> preselectedCopyIds) {
        rows.stream()
                .filter(r -> preselectedCopyIds.contains(r.status.copy().id()))
                .findFirst()
                .flatMap(r -> branchBox.getItems().stream()
                        .filter(b -> b.id() == r.status.copy().branch().id()).findFirst())
                .ifPresent(branchBox::setValue);
    }

    private void updateFilter() {
        String needle = search.getText() == null ? ""
                : search.getText().trim().toLowerCase(Locale.ROOT);
        RentalBranch branch = branchBox.getValue();
        placeholder.setText(actor.isAdmin() || branch != null
                ? "No rentable copy matches" : "Choose a pick-up branch first");
        visibleRows.setPredicate(row ->
                (actor.isAdmin() || (branch != null && row.status.copy().branch().id() == branch.id()))
                        && row.searchText().contains(needle));
    }

    private void updateSummary() {
        List<CopyRow> selected = rows.stream().filter(CopyRow::isSelected).toList();
        BigDecimal total = selected.stream().map(CopyRow::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (selected.isEmpty()) {
            summary.setText("No copy selected");
        } else {
            summary.setText(selected.size() + (selected.size() == 1 ? " copy" : " copies")
                    + "  \u00b7  total " + Ui.money(total)
                    + "  \u00b7  due back " + rentals.today().plusDays(7));
        }
    }

    /**
     * One rentable copy; the selection survives filtering.
     */
    private static final class CopyRow {
        private final MovieSummary movie;
        private final CopyStatus status;
        private final BooleanProperty selected = new SimpleBooleanProperty(false);

        CopyRow(MovieSummary movie, CopyStatus status) {
            this.movie = movie;
            this.status = status;
        }

        boolean isSelected() {
            return selected.get();
        }

        BigDecimal price() {
            return PriceList.priceFor(status.copy().format());
        }

        String searchText() {
            return (movie.movie().title() + " " + status.copy().format().dbValue() + " "
                    + status.copy().branch().name()).toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Check box, title, format/branch line and price; clicking anywhere on
     * the row toggles the selection.
     */
    private static final class CopyCell extends ListCell<CopyRow> {
        private final CheckBox check = new CheckBox();
        private final Label title = Ui.label("", "copy-format");
        private final Label meta = Ui.label("", "muted");
        private final Label price = Ui.label("", "muted");
        private final HBox box = new HBox(12, check, new VBox(2, title, meta), Ui.spacer(), price);
        private CopyRow bound;

        CopyCell() {
            box.setAlignment(Pos.CENTER_LEFT);
            check.setMouseTransparent(true);
            check.setFocusTraversable(false);
            setOnMouseClicked(e -> {
                if (getItem() != null) {
                    getItem().selected.set(!getItem().isSelected());
                }
            });
        }

        @Override
        protected void updateItem(CopyRow row, boolean empty) {
            super.updateItem(row, empty);
            if (bound != null) {
                check.selectedProperty().unbindBidirectional(bound.selected);
                bound = null;
            }
            if (empty || row == null) {
                setGraphic(null);
                return;
            }
            bound = row;
            check.selectedProperty().bindBidirectional(row.selected);
            title.setText(row.movie.movie().title());
            meta.setText(row.status.copy().format().dbValue() + "  \u00b7  "
                    + row.status.copy().branch().name() + "  \u00b7  copy #" + row.status.copy().id());
            price.setText(Ui.money(row.price()));
            setGraphic(box);
        }
    }
}
