package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.repository.CustomerRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CustomerCsvRepository implements CustomerRepository {

    private static final String TABLE = "Customer";

    private final CsvLoader loader;

    public CustomerCsvRepository(CsvLoader loader) {
        this.loader = loader;
    }

    @Override
    public Optional<Customer> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "customer_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Customer> findAll() {
        List<Customer> customers = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            customers.add(map(row));
        }
        return customers;
    }

    @Override
    public Customer insert(Customer customer) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("customer_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("customer_id", String.valueOf(id));
        row.put("first_name", customer.firstName());
        row.put("last_name", customer.lastName());
        row.put("phone", customer.phone());
        table.append(row);
        return customer.withId(id);
    }

    private Customer map(Map<String, String> row) {
        return new Customer(
                CsvLoader.integer(row, "customer_id"),
                CsvLoader.required(row, "first_name"),
                CsvLoader.required(row, "last_name"),
                CsvLoader.text(row, "phone"));
    }
}
