package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.CustomerMapper;
import cz.vsb.fei.jat.repository.CustomerRepository;

import java.util.List;
import java.util.Optional;

public class CustomerSqlRepository implements CustomerRepository {

    private static final String SELECT =
            "SELECT customer_id AS c_id, first_name AS c_first_name, "
                    + "last_name AS c_last_name, phone AS c_phone FROM dbo.Customer";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public CustomerSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Customer> findById(int id) {
        Customer known = identityMap.get(Customer.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE customer_id = ?", new Object[]{id},
                        rs -> CustomerMapper.map(rs, "c_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<Customer> findAll() {
        return jdbc.query(SELECT + " ORDER BY customer_id", new Object[0],
                rs -> CustomerMapper.map(rs, "c_", identityMap));
    }

    @Override
    public Customer insert(Customer customer) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Customer (first_name, last_name, phone) VALUES (?, ?, ?)",
                new Object[]{customer.firstName(), customer.lastName(), customer.phone()});
        return identityMap.register(Customer.class, id, customer.withId(id));
    }

    @Override
    public void update(Customer customer) {
        int rows = jdbc.update("UPDATE dbo.Customer SET first_name = ?, last_name = ?, phone = ? "
                        + "WHERE customer_id = ?",
                new Object[]{customer.firstName(), customer.lastName(), customer.phone(),
                        customer.id()});
        if (rows == 0) {
            throw new cz.vsb.fei.jat.domain.NotFoundException(
                    "Customer " + customer.id() + " does not exist");
        }
        identityMap.remove(Customer.class, customer.id());
        invalidateRentals();
    }

    /** Aggregates built from the changed row must be rebuilt on the next read. */
    private void invalidateRentals() {
        identityMap.removeAll(cz.vsb.fei.jat.domain.Rental.class);
        identityMap.removeAll(cz.vsb.fei.jat.domain.RentalItem.class);
    }
}
