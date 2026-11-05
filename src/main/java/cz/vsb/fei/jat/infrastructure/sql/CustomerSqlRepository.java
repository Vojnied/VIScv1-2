package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.infrastructure.sql.mapper.CustomerMapper;
import cz.vsb.fei.jat.repository.CustomerRepository;

import java.util.List;
import java.util.Optional;

public class CustomerSqlRepository implements CustomerRepository {

    private static final String SELECT =
            "SELECT customer_id AS c_id, first_name AS c_first_name, "
                    + "last_name AS c_last_name, phone AS c_phone FROM dbo.Customer";

    private final Jdbc jdbc;

    public CustomerSqlRepository(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Customer> findById(int id) {
        return jdbc.query(SELECT + " WHERE customer_id = ?", new Object[]{id},
                        rs -> CustomerMapper.map(rs, "c_"))
                .stream()
                .findFirst();
    }

    @Override
    public List<Customer> findAll() {
        return jdbc.query(SELECT + " ORDER BY customer_id", new Object[0],
                rs -> CustomerMapper.map(rs, "c_"));
    }

    @Override
    public Customer insert(Customer customer) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Customer (first_name, last_name, phone) VALUES (?, ?, ?)",
                new Object[]{customer.firstName(), customer.lastName(), customer.phone()});
        return customer.withId(id);
    }
}
