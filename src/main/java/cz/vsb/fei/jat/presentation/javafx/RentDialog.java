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

//Form for creating a new rental
class RentDialog extends Dialog<Rental> {

    private final RentalService rentalService;
    private final User actor;
    private final ComboBox<Customer> customerBox = new ComboBox<>();
    private final ComboBox<Employee> employeeBox = new ComboBox<>();
    private final ComboBox<RentalBranch> branchBox = new ComboBox<>();
    private final TextField searchField = new TextField();
    private final ObservableList<CopyRow> copyRows = FXCollections.observableArrayList();
    private final FilteredList<CopyRow> visibleRows = new FilteredList<>(copyRows);
    private final Label summaryLabel = Ui.label("", "muted");
    private final Label errorLabel = Ui.label("", "form-error");
    private final Label placeholder = Ui.label("", "muted");

    RentDialog(RentalService rentalService, CustomerService customerService,
               CatalogService catalogService, User actor, Customer presetCustomer,
               List<Integer> preselectedCopyIds) {
        this.rentalService = rentalService;
        this.actor = actor;
        Ui.styleDialog(this);
        setTitle("New rental");
        setHeaderText(actor.isAdmin() ? "Create a rental" : "Rent movies");

        loadRentableCopies(catalogService, preselectedCopyIds);

        GridPane partiesGrid = new GridPane();
        partiesGrid.setHgap(14);
        partiesGrid.setVgap(8);
        if (actor.isAdmin()) {
            List<Customer> customerList = FxError.call(() -> customerService.listCustomers(actor));
            customerBox.setItems(FXCollections.observableArrayList(
                    customerList == null ? List.of() : customerList));
            Ui.textCells(customerBox, Ui::customerText);
            customerBox.setPromptText("Choose a customer");
            if (presetCustomer != null) {
                customerBox.getItems().stream().filter(customer -> customer.id() == presetCustomer.id())
                        .findFirst().ifPresent(customerBox::setValue);
            }
            List<Employee> employeeList = FxError.call(rentalService::listEmployees);
            employeeBox.setItems(FXCollections.observableArrayList(
                    employeeList == null ? List.of() : employeeList));
            Ui.textCells(employeeBox, Ui::employeeText);
            employeeBox.setPromptText("Processed by");
            if (actor.employeeId() != null) {
                employeeBox.getItems().stream().filter(employee -> employee.id() == actor.employeeId())
                        .findFirst().ifPresent(employeeBox::setValue);
                employeeBox.setDisable(true);
            }
            customerBox.setMaxWidth(Double.MAX_VALUE);
            employeeBox.setMaxWidth(Double.MAX_VALUE);
            partiesGrid.addRow(0, Ui.label("Customer", "form-label"), customerBox);
            partiesGrid.addRow(1, Ui.label("Employee", "form-label"), employeeBox);
            GridPane.setHgrow(customerBox, Priority.ALWAYS);
        } else {
            Customer signedInCustomer = actor.customerId() == null ? null
                    : FxError.call(() -> customerService.getCustomer(actor, actor.customerId()));
            List<RentalBranch> branches = FxError.call(rentalService::listBranches);
            branchBox.setItems(FXCollections.observableArrayList(
                    branches == null ? List.of() : branches));
            Ui.textCells(branchBox, branch -> branch.name() + "  \u00b7  " + branch.address());
            branchBox.setMaxWidth(Double.MAX_VALUE);
            branchBox.valueProperty().addListener((obs, old, branch) -> {
                copyRows.stream().filter(row -> branch == null
                                || row.status.copy().branch().id() != branch.id())
                        .forEach(row -> row.selected.set(false));
                applyFilter();
            });
            preselectBranch(preselectedCopyIds);
            partiesGrid.addRow(0, Ui.label("Customer", "form-label"),
                    new Label(signedInCustomer == null ? "-" : Ui.fullName(signedInCustomer)));
            partiesGrid.addRow(1, Ui.label("Pick-up branch", "form-label"), branchBox);
            GridPane.setHgrow(branchBox, Priority.ALWAYS);
        }

        ListView<CopyRow> copyList = new ListView<>(visibleRows);
        copyList.setCellFactory(listView -> new CopyCell());
        copyList.setPrefHeight(300);
        copyList.setPlaceholder(placeholder);
        searchField.textProperty().addListener((obs, old, text) -> applyFilter());
        applyFilter();

        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        updateSummary();

        HBox summaryRow = new HBox(10, summaryLabel);
        summaryRow.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(12, partiesGrid,
                Ui.section("Rentable copies"),
                Ui.searchField(searchField, "Filter by title, format or branch"),
                copyList, summaryRow, errorLabel);
        content.setPrefWidth(620);
        getDialogPane().setContent(content);

        ButtonType rentType = new ButtonType("Rent", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(rentType, ButtonType.CANCEL);
        Button rentButton = (Button) getDialogPane().lookupButton(rentType);
        rentButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                setResult(createRental());
            } catch (RuntimeException e) {
                errorLabel.setText(e.getMessage());
                errorLabel.setVisible(true);
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == rentType ? getResult() : null);
    }

    private Rental createRental() {
        List<Integer> copyIds = copyRows.stream().filter(CopyRow::isSelected)
                .map(row -> row.status.copy().id()).toList();
        if (actor.isAdmin()) {
            Customer customer = customerBox.getValue();
            Employee employee = employeeBox.getValue();
            if (customer == null || employee == null) {
                throw new IllegalArgumentException("Choose a customer and an employee first.");
            }
            if (copyIds.isEmpty()) {
                throw new IllegalArgumentException("Select at least one copy.");
            }
            return rentalService.rent(actor, customer.id(), employee.id(), copyIds);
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
        return rentalService.rentAtBranch(actor, actor.customerId(), branch.id(), copyIds);
    }

    private void loadRentableCopies(CatalogService catalogService, List<Integer> preselected) {
        List<MovieSummary> movies = FxError.call(catalogService::listCatalog);
        if (movies == null) {
            return;
        }
        for (MovieSummary movie : movies) {
            for (CopyStatus status : movie.availableCopies()) {
                CopyRow row = new CopyRow(movie, status);
                row.selected.set(preselected.contains(status.copy().id()));
                row.selected.addListener((obs, old, value) -> updateSummary());
                copyRows.add(row);
            }
        }
    }

    private void preselectBranch(List<Integer> preselectedCopyIds) {
        copyRows.stream()
                .filter(row -> preselectedCopyIds.contains(row.status.copy().id()))
                .findFirst()
                .flatMap(row -> branchBox.getItems().stream()
                        .filter(branch -> branch.id() == row.status.copy().branch().id()).findFirst())
                .ifPresent(branchBox::setValue);
    }

    private void applyFilter() {
        String query = searchField.getText() == null ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        RentalBranch branch = branchBox.getValue();
        placeholder.setText(actor.isAdmin() || branch != null
                ? "No rentable copy matches" : "Choose a pick-up branch first");
        visibleRows.setPredicate(row ->
                (actor.isAdmin() || (branch != null && row.status.copy().branch().id() == branch.id()))
                        && row.searchText().contains(query));
    }

    private void updateSummary() {
        List<CopyRow> selected = copyRows.stream().filter(CopyRow::isSelected).toList();
        BigDecimal total = selected.stream().map(CopyRow::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (selected.isEmpty()) {
            summaryLabel.setText("No copy selected");
        } else {
            summaryLabel.setText(selected.size() + (selected.size() == 1 ? " copy" : " copies")
                    + "  \u00b7  total " + Ui.money(total)
                    + "  \u00b7  due back " + rentalService.today().plusDays(7));
        }
    }

    private static final class CopyRow {
        private final MovieSummary summary;
        private final CopyStatus status;
        private final BooleanProperty selected = new SimpleBooleanProperty(false);

        CopyRow(MovieSummary summary, CopyStatus status) {
            this.summary = summary;
            this.status = status;
        }

        boolean isSelected() {
            return selected.get();
        }

        BigDecimal price() {
            return PriceList.priceFor(status.copy().format());
        }

        String searchText() {
            return (summary.movie().title() + " " + status.copy().format().dbValue() + " "
                    + status.copy().branch().name()).toLowerCase(Locale.ROOT);
        }
    }

    private static final class CopyCell extends ListCell<CopyRow> {
        private final CheckBox checkBox = new CheckBox();
        private final Label title = Ui.label("", "copy-format");
        private final Label details = Ui.label("", "muted");
        private final Label price = Ui.label("", "muted");
        private final HBox layout = new HBox(12, checkBox, new VBox(2, title, details), Ui.spacer(), price);
        private CopyRow boundRow;

        CopyCell() {
            layout.setAlignment(Pos.CENTER_LEFT);
            checkBox.setMouseTransparent(true);
            checkBox.setFocusTraversable(false);
            setOnMouseClicked(e -> {
                if (getItem() != null) {
                    getItem().selected.set(!getItem().isSelected());
                }
            });
        }

        @Override
        protected void updateItem(CopyRow row, boolean empty) {
            super.updateItem(row, empty);
            if (boundRow != null) {
                checkBox.selectedProperty().unbindBidirectional(boundRow.selected);
                boundRow = null;
            }
            if (empty || row == null) {
                setGraphic(null);
                return;
            }
            boundRow = row;
            checkBox.selectedProperty().bindBidirectional(row.selected);
            title.setText(row.summary.movie().title());
            details.setText(row.status.copy().format().dbValue() + "  \u00b7  "
                    + row.status.copy().branch().name() + "  \u00b7  copy #" + row.status.copy().id());
            price.setText(Ui.money(row.price()));
            setGraphic(layout);
        }
    }
}
