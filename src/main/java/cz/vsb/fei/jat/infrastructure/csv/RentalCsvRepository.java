package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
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

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public RentalCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Rental> findById(int id) {
        Rental known = identityMap.get(Rental.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return findAll().stream().filter(rental -> rental.id() == id).findFirst();
    }

    @Override
    public List<Rental> findAll() {
        Map<Integer, MovieCopy> copiesById = new HashMap<>();
        for (MovieCopy copy : unit.copies().findAll()) {
            copiesById.put(copy.id(), copy);
        }
        Map<Integer, List<Map<String, String>>> itemsByRental = new HashMap<>();
        for (Map<String, String> row : unit.loader().rows(ITEM)) {
            itemsByRental.computeIfAbsent(CsvLoader.integer(row, "rental_id"),
                    key -> new ArrayList<>()).add(row);
        }
        List<Rental> rentals = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            int rentalId = CsvLoader.integer(row, "rental_id");
            rentals.add(mapRental(row, itemsByRental.getOrDefault(rentalId, List.of()), copiesById));
        }
        rentals.sort(Comparator.comparingInt(Rental::id));
        return rentals;
    }

    /**
     * Inserts exactly one rental header row and returns it with its id; the
     * items are NOT inserted here (they belong to RentalItemRepository).
     * Deliberately NOT registered in the identity map: this header has no
     * items yet, so caching it would poison later aggregate reads.
     */
    @Override
    public Rental insert(Rental rental) {
        int rentalId = unit.nextId(TABLE, "rental_id");
        Map<String, String> rentalRow = new LinkedHashMap<>();
        rentalRow.put("rental_id", String.valueOf(rentalId));
        rentalRow.put("customer_id", String.valueOf(rental.customer().id()));
        rentalRow.put("employee_id", String.valueOf(rental.employee().id()));
        rentalRow.put("branch_id", String.valueOf(rental.branch().id()));
        rentalRow.put("rental_date", rental.rentalDate().toString());
        rentalRow.put("status", rental.status().dbValue());
        unit.stage(TABLE, rentalRow);
        return rental.withId(rentalId);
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
    public List<Rental> findActiveByCustomer(int customerId) {
        List<Rental> result = new ArrayList<>();
        for (Rental rental : findActive()) {
            if (rental.customer().id() == customerId) {
                result.add(rental);
            }
        }
        return result;
    }

    @Override
    public void markItemReturned(int rentalItemId, LocalDate returnDate) {
        List<Map<String, String>> rows = unit.rowsForWrite(ITEM);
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
        unit.replace(ITEM, rows);
        identityMap.remove(RentalItem.class, rentalItemId);
        identityMap.removeAll(Rental.class);
    }

    @Override
    public void updateStatus(int rentalId, RentalStatus status) {
        List<Map<String, String>> rows = unit.rowsForWrite(TABLE);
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
        unit.replace(TABLE, rows);
        identityMap.remove(Rental.class, rentalId);
    }

    @Override
    public void deleteOpenItems(int rentalId) {
        List<Map<String, String>> rows = unit.rowsForWrite(ITEM);
        rows.removeIf(row -> CsvLoader.integer(row, "rental_id") == rentalId
                && CsvLoader.date(row, "return_date") == null);
        unit.replace(ITEM, rows);
        identityMap.removeAll(RentalItem.class);
        identityMap.remove(Rental.class, rentalId);
    }

    private Rental mapRental(Map<String, String> row, List<Map<String, String>> itemRows,
                             Map<Integer, MovieCopy> copiesById) {
        int rentalId = CsvLoader.integer(row, "rental_id");
        Rental known = identityMap.get(Rental.class, rentalId);
        if (known != null) {
            return known;
        }
        Customer customer = unit.customers().findById(CsvLoader.integer(row, "customer_id"))
                .orElseThrow(() -> new NotFoundException("Customer does not exist"));
        Employee employee = unit.employees().findById(CsvLoader.integer(row, "employee_id"))
                .orElseThrow(() -> new NotFoundException("Employee does not exist"));
        RentalBranch branch = unit.branches().findById(CsvLoader.integer(row, "branch_id"))
                .orElseThrow(() -> new NotFoundException("Rental branch does not exist"));
        List<RentalItem> items = new ArrayList<>();
        for (Map<String, String> itemRow : itemRows) {
            items.add(mapItem(itemRow, copiesById));
        }
        items.sort(Comparator.comparingInt(RentalItem::id));
        return identityMap.register(Rental.class, rentalId, new Rental(
                rentalId,
                customer,
                employee,
                branch,
                CsvLoader.date(row, "rental_date"),
                RentalStatus.fromDb(CsvLoader.required(row, "status")),
                items));
    }

    private RentalItem mapItem(Map<String, String> row, Map<Integer, MovieCopy> copiesById) {
        int itemId = CsvLoader.integer(row, "rental_item_id");
        RentalItem known = identityMap.get(RentalItem.class, itemId);
        if (known != null) {
            return known;
        }
        int copyId = CsvLoader.integer(row, "copy_id");
        MovieCopy copy = copiesById.get(copyId);
        if (copy == null) {
            throw new NotFoundException("Movie copy " + copyId + " does not exist");
        }
        return identityMap.register(RentalItem.class, itemId, new RentalItem(
                itemId,
                copy,
                CsvLoader.date(row, "due_date"),
                CsvLoader.date(row, "return_date"),
                CsvLoader.decimal(row, "price")));
    }
}
