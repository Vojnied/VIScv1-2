package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.CustomerRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CustomerCsvRepository implements CustomerRepository {

    private static final String TABLE = "Customer";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public CustomerCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Customer> findById(int id) {
        Customer known = identityMap.get(Customer.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "customer_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Customer> findAll() {
        List<Customer> customers = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            customers.add(map(row));
        }
        return customers;
    }

    @Override
    public Customer insert(Customer customer) {
        int id = unit.nextId(TABLE, "customer_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("customer_id", String.valueOf(id));
        row.put("first_name", customer.firstName());
        row.put("last_name", customer.lastName());
        row.put("phone", customer.phone());
        unit.stageAppend(TABLE, row);
        return identityMap.register(Customer.class, id, customer.withId(id));
    }

    private Customer map(Map<String, String> row) {
        int id = CsvLoader.integer(row, "customer_id");
        Customer known = identityMap.get(Customer.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Customer.class, id, new Customer(
                id,
                CsvLoader.required(row, "first_name"),
                CsvLoader.required(row, "last_name"),
                CsvLoader.text(row, "phone")));
    }

    @Override
    public void update(Customer customer) {
        List<Map<String, String>> rows = unit.rowsForWrite(TABLE);
        Map<String, String> row = rows.stream()
                .filter(r -> CsvLoader.integer(r, "customer_id") == customer.id())
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        "Customer " + customer.id() + " does not exist"));
        row.put("first_name", customer.firstName());
        row.put("last_name", customer.lastName());
        row.put("phone", customer.phone());
        unit.stageReplace(TABLE, rows);
        identityMap.remove(Customer.class, customer.id());
        forgetCachedRentals();
    }

    private void forgetCachedRentals() {
        identityMap.removeAll(Rental.class);
        identityMap.removeAll(RentalItem.class);
    }
}
