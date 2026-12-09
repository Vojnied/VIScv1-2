package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import javafx.util.StringConverter;

/**
 * Modal dialog for creating a rental: pick a customer, an employee and one or
 * more rentable copies. A copy is rentable when it is in good condition and
 * not currently rented out; only rentable copies are listed. The rental is
 * created through {@link RentalService#rent} when the dialog closes with OK;
 * on failure an alert is shown and the dialog stays open.
 */
class RentDialog extends Dialog<Rental> {

    private final RentalService rentals;
    private final User actor;
    private final ComboBox<Customer> customerBox = new ComboBox<>();
    private final ComboBox<Employee> employeeBox = new ComboBox<>();
    private final ListView<CopyRow> copyList = new ListView<>();

    RentDialog(RentalService rentals, CustomerService customers, CatalogService catalog,
               User actor) {
        this.rentals = rentals;
        this.actor = actor;
        setTitle("Rent copies");
        setHeaderText("Create a rental: customer, employee and copies.");

        List<Customer> customerList = customerChoices(customers);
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
                setText(empty || item == null ? null : customerText(item));
            }
        });
        customerBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Customer customer) {
                return customer == null ? null : customerText(customer);
            }

            @Override
            public Customer fromString(String string) {
                return null;
            }
        });
        customerBox.setPromptText("Customer");

        List<Employee> employeeList = FxError.call(rentals::listEmployees);
        employeeBox.setItems(FXCollections.observableArrayList(
                employeeList == null ? List.of() : employeeList));
        employeeBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Employee item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : employeeText(item));
            }
        });
        employeeBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Employee employee) {
                return employee == null ? null : employeeText(employee);
            }

            @Override
            public Employee fromString(String string) {
                return null;
            }
        });
        employeeBox.setPromptText("Employee");

        copyList.setCellFactory(CheckBoxListCell.forListView(CopyRow::selectedProperty));
        copyList.setPrefHeight(260);
        copyList.setPlaceholder(new Label("No copies are rentable right now"));
        copyList.setItems(FXCollections.observableArrayList(rentableRows(catalog)));

        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button rentButton = (Button) getDialogPane().lookupButton(ButtonType.OK);
        rentButton.setText("Rent");
        rentButton.addEventFilter(ActionEvent.ACTION, event -> {
            Customer customer = customerBox.getSelectionModel().getSelectedItem();
            Employee employee = employeeBox.getSelectionModel().getSelectedItem();
            List<Integer> copyIds = selectedCopyIds();
            if (customer == null || employee == null) {
                FxError.show("Select a customer and an employee first.");
                event.consume();
                return;
            }
            if (copyIds.isEmpty()) {
                FxError.show("Select at least one copy.");
                event.consume();
                return;
            }
            Rental rental = FxError.call(() ->
                    rentals.rent(actor, customer.id(), employee.id(), copyIds));
            if (rental == null) {
                event.consume();
            } else {
                setResult(rental);
            }
        });

        HBox people = new HBox(10, customerBox, employeeBox);
        customerBox.setPrefWidth(280);
        employeeBox.setPrefWidth(280);
        VBox form = new VBox(10,
                new Label("Customer and employee:"),
                people,
                new Label("Available copies (good condition only):"),
                copyList);
        form.setPrefWidth(620);
        getDialogPane().setContent(form);
        getDialogPane().setMinWidth(Region.USE_PREF_SIZE);

        // Keep the Rental stored by the OK-button filter instead of letting
        // JavaFX cast the clicked ButtonType to Rental.
        setResultConverter(buttonType -> buttonType == ButtonType.OK ? getResult() : null);
    }

    private List<Customer> customerChoices(CustomerService customers) {
        if (actor.isAdmin()) {
            return FxError.call(() -> customers.listCustomers(actor));
        }
        if (actor.customerId() == null) {
            return List.of();
        }
        Customer own = FxError.call(() -> customers.getCustomer(actor, actor.customerId()));
        return own == null ? List.of() : List.of(own);
    }

    static RentDialog forCustomer(RentalService rentals, CustomerService customers,
            CatalogService catalog, User actor, Customer preset) {
        RentDialog dialog = new RentDialog(rentals, customers, catalog, actor);
        dialog.customerBox.getSelectionModel().select(preset);
        return dialog;
    }

    private List<Integer> selectedCopyIds() {
        List<Integer> ids = new ArrayList<>();
        for (CopyRow row : copyList.getItems()) {
            if (row.isSelected()) {
                ids.add(row.copy.id());
            }
        }
        return ids;
    }

    private static List<CopyRow> rentableRows(CatalogService catalog) {
        List<CopyRow> rows = new ArrayList<>();
        List<Movie> movieList = FxError.call(catalog::listMovies);
        if (movieList == null) {
            return rows;
        }
        for (Movie movie : movieList) {
            List<MovieCopy> copies = FxError.call(() -> catalog.listCopies(movie.id()));
            if (copies == null) {
                continue;
            }
            for (MovieCopy copy : copies) {
                Boolean available = FxError.call(() -> catalog.isCopyAvailable(copy.id()));
                if (available != null && available
                        && copy.condition() == CopyCondition.GOOD) {
                    rows.add(new CopyRow(copy, movie));
                }
            }
        }
        return rows;
    }

    private static String customerText(Customer customer) {
        return "#" + customer.id() + " " + customer.firstName() + " " + customer.lastName();
    }

    private static String employeeText(Employee employee) {
        return "#" + employee.id() + " " + employee.firstName() + " "
                + employee.lastName() + " (" + employee.branch().name() + ")";
    }

    /**
     * One selectable rentable copy in the dialog list.
     */
    static final class CopyRow {

        private final MovieCopy copy;
        private final Movie movie;
        private final BooleanProperty selected = new SimpleBooleanProperty(false);

        CopyRow(MovieCopy copy, Movie movie) {
            this.copy = copy;
            this.movie = movie;
        }

        BooleanProperty selectedProperty() {
            return selected;
        }

        boolean isSelected() {
            return selected.get();
        }

        MovieCopy copy() {
            return copy;
        }

        @Override
        public String toString() {
            return "#" + copy.id() + " " + movie.title()
                    + " [" + copy.format().dbValue() + ", " + copy.branch().name() + "]";
        }
    }
}
