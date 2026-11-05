package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.repository.CustomerRepository;
import cz.vsb.fei.jat.repository.EmployeeRepository;
import cz.vsb.fei.jat.repository.MovieCopyRepository;
import cz.vsb.fei.jat.repository.RentalBranchRepository;
import cz.vsb.fei.jat.repository.RentalRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RentalCsvRepository implements RentalRepository {

    private static final String TABLE = "Rental";
    private static final String ITEM = "RentalItem";

    private final CsvLoader loader;
    private final CustomerRepository customers;
    private final EmployeeRepository employees;
    private final RentalBranchRepository branches;
    private final MovieCopyRepository copies;

    public RentalCsvRepository(CsvLoader loader, CustomerRepository customers,
                               EmployeeRepository employees, RentalBranchRepository branches,
                               MovieCopyRepository copies) {
        this.loader = loader;
        this.customers = customers;
        this.employees = employees;
        this.branches = branches;
        this.copies = copies;
    }

    @Override
    public Optional<Rental> findById(int id) {
        return findAll().stream().filter(rental -> rental.id() == id).findFirst();
    }

    @Override
    public List<Rental> findAll() {
        Map<Integer, MovieCopy> copiesById = new HashMap<>();
        for (MovieCopy copy : copies.findAll()) {
            copiesById.put(copy.id(), copy);
        }
        Map<Integer, List<Map<String, String>>> itemsByRental = new HashMap<>();
        for (Map<String, String> row : loader.rows(ITEM)) {
            itemsByRental.computeIfAbsent(CsvLoader.integer(row, "rental_id"),
                    key -> new ArrayList<>()).add(row);
        }
        List<Rental> rentals = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            int rentalId = CsvLoader.integer(row, "rental_id");
            rentals.add(mapRental(row, itemsByRental.getOrDefault(rentalId, List.of()), copiesById));
        }
        rentals.sort(Comparator.comparingInt(Rental::id));
        return rentals;
    }

    @Override
    public Rental insert(Rental rental) {
        CsvTable rentalTable = loader.table(TABLE);
        int rentalId = rentalTable.nextId("rental_id");
        Map<String, String> rentalRow = new LinkedHashMap<>();
        rentalRow.put("rental_id", String.valueOf(rentalId));
        rentalRow.put("customer_id", String.valueOf(rental.customer().id()));
        rentalRow.put("employee_id", String.valueOf(rental.employee().id()));
        rentalRow.put("branch_id", String.valueOf(rental.branch().id()));
        rentalRow.put("rental_date", rental.rentalDate().toString());
        rentalRow.put("status", rental.status().dbValue());
        rentalTable.append(rentalRow);

        CsvTable itemTable = loader.table(ITEM);
        List<RentalItem> savedItems = new ArrayList<>();
        for (RentalItem item : rental.items()) {
            int itemId = itemTable.nextId("rental_item_id");
            Map<String, String> itemRow = new LinkedHashMap<>();
            itemRow.put("rental_item_id", String.valueOf(itemId));
            itemRow.put("rental_id", String.valueOf(rentalId));
            itemRow.put("copy_id", String.valueOf(item.copy().id()));
            itemRow.put("due_date", item.dueDate().toString());
            itemRow.put("return_date",
                    item.returnDate() == null ? "" : item.returnDate().toString());
            itemRow.put("price", item.price().toPlainString());
            itemTable.append(itemRow);
            savedItems.add(item.withId(itemId));
        }
        return new Rental(rentalId, rental.customer(), rental.employee(), rental.branch(),
                rental.rentalDate(), rental.status(), savedItems);
    }

    @Override
    public List<Rental> findByCustomer(int customerId) {
        List<Rental> result = new ArrayList<>();
        for (Rental rental : findAll()) {
            if (rental.customer().id() == customerId) {
                result.add(rental);
            }
        }
        return result;
    }

    @Override
    public List<Rental> findActive() {
        List<Rental> result = new ArrayList<>();
        for (Rental rental : findAll()) {
            if (rental.status() == RentalStatus.ACTIVE) {
                result.add(rental);
            }
        }
        return result;
    }

    @Override
    public void markItemReturned(int rentalItemId, LocalDate returnDate) {
        List<Map<String, String>> rows = loader.rows(ITEM);
        boolean found = false;
        for (Map<String, String> row : rows) {
            if (CsvLoader.integer(row, "rental_item_id") == rentalItemId) {
                row.put("return_date", returnDate.toString());
                found = true;
            }
        }
        if (!found) {
            throw new NotFoundException("Rental item " + rentalItemId + " does not exist");
        }
        loader.table(ITEM).writeAll(rows);
    }

    @Override
    public void updateStatus(int rentalId, RentalStatus status) {
        List<Map<String, String>> rows = loader.rows(TABLE);
        boolean found = false;
        for (Map<String, String> row : rows) {
            if (CsvLoader.integer(row, "rental_id") == rentalId) {
                row.put("status", status.dbValue());
                found = true;
            }
        }
        if (!found) {
            throw new NotFoundException("Rental " + rentalId + " does not exist");
        }
        loader.table(TABLE).writeAll(rows);
    }

    @Override
    public void deleteOpenItems(int rentalId) {
        List<Map<String, String>> rows = loader.rows(ITEM);
        rows.removeIf(row -> CsvLoader.integer(row, "rental_id") == rentalId
                && CsvLoader.date(row, "return_date") == null);
        loader.table(ITEM).writeAll(rows);
    }

    private Rental mapRental(Map<String, String> row, List<Map<String, String>> itemRows,
                             Map<Integer, MovieCopy> copiesById) {
        int rentalId = CsvLoader.integer(row, "rental_id");
        Customer customer = customers.findById(CsvLoader.integer(row, "customer_id"))
                .orElseThrow(() -> new NotFoundException("Customer does not exist"));
        Employee employee = employees.findById(CsvLoader.integer(row, "employee_id"))
                .orElseThrow(() -> new NotFoundException("Employee does not exist"));
        RentalBranch branch = branches.findById(CsvLoader.integer(row, "branch_id"))
                .orElseThrow(() -> new NotFoundException("Rental branch does not exist"));
        List<RentalItem> items = new ArrayList<>();
        for (Map<String, String> itemRow : itemRows) {
            items.add(mapItem(itemRow, copiesById));
        }
        items.sort(Comparator.comparingInt(RentalItem::id));
        return new Rental(
                rentalId,
                customer,
                employee,
                branch,
                CsvLoader.date(row, "rental_date"),
                RentalStatus.fromDb(CsvLoader.required(row, "status")),
                items);
    }

    private RentalItem mapItem(Map<String, String> row, Map<Integer, MovieCopy> copiesById) {
        int copyId = CsvLoader.integer(row, "copy_id");
        MovieCopy copy = copiesById.get(copyId);
        if (copy == null) {
            throw new NotFoundException("Movie copy " + copyId + " does not exist");
        }
        return new RentalItem(
                CsvLoader.integer(row, "rental_item_id"),
                copy,
                CsvLoader.date(row, "due_date"),
                CsvLoader.date(row, "return_date"),
                CsvLoader.decimal(row, "price"));
    }
}
