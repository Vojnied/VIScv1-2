package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.RentalItemMapper;
import cz.vsb.fei.jat.infrastructure.sql.mapper.RentalMapper;
import cz.vsb.fei.jat.repository.RentalRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

public class RentalSqlRepository implements RentalRepository {

    private static final String SELECT =
            "SELECT r.rental_id AS r_id, r.rental_date AS r_rental_date, r.status AS r_status, "
                    + "c.customer_id AS c_id, c.first_name AS c_first_name, "
                    + "c.last_name AS c_last_name, c.phone AS c_phone, "
                    + "e.employee_id AS e_id, e.first_name AS e_first_name, "
                    + "e.last_name AS e_last_name, "
                    + "eb.branch_id AS e_branch_id, eb.name AS e_branch_name, "
                    + "eb.address AS e_branch_address, "
                    + "rb.branch_id AS rb_id, rb.name AS rb_name, rb.address AS rb_address, "
                    + "ri.rental_item_id AS ri_id, ri.due_date AS ri_due_date, "
                    + "ri.return_date AS ri_return_date, ri.price AS ri_price, "
                    + "mc.copy_id AS ri_copy_id, mc.format AS ri_copy_format, "
                    + "mc.copy_condition AS ri_copy_condition, "
                    + "m.movie_id AS ri_copy_movie_id, m.title AS ri_copy_movie_title, "
                    + "m.release_year AS ri_copy_movie_release_year, "
                    + "m.duration_minutes AS ri_copy_movie_duration_minutes, "
                    + "cb.branch_id AS ri_copy_branch_id, cb.name AS ri_copy_branch_name, "
                    + "cb.address AS ri_copy_branch_address "
                    + "FROM dbo.Rental r "
                    + "JOIN dbo.Customer c ON c.customer_id = r.customer_id "
                    + "JOIN dbo.Employee e ON e.employee_id = r.employee_id "
                    + "JOIN dbo.RentalBranch eb ON eb.branch_id = e.branch_id "
                    + "JOIN dbo.RentalBranch rb ON rb.branch_id = r.branch_id "
                    + "LEFT JOIN dbo.RentalItem ri ON ri.rental_id = r.rental_id "
                    + "LEFT JOIN dbo.MovieCopy mc ON mc.copy_id = ri.copy_id "
                    + "LEFT JOIN dbo.Movie m ON m.movie_id = mc.movie_id "
                    + "LEFT JOIN dbo.RentalBranch cb ON cb.branch_id = mc.branch_id";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public RentalSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Rental> findById(int id) {
        Rental known = identityMap.get(Rental.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return load("r.rental_id = ?", new Object[]{id}).stream().findFirst();
    }

    @Override
    public List<Rental> findAll() {
        return load("", new Object[0]);
    }

    /**
     * Inserts exactly one rental header row and returns it with its id; the
     * items are NOT inserted here (they belong to RentalItemRepository).
     * Deliberately NOT registered in the identity map: this header has no
     * items yet, so caching it would poison later aggregate reads.
     */
    @Override
    public Rental insert(Rental rental) {
        int rentalId = jdbc.insertReturningKey(
                "INSERT INTO dbo.Rental (customer_id, employee_id, branch_id, rental_date, status) "
                        + "VALUES (?, ?, ?, ?, ?)",
                new Object[]{rental.customer().id(), rental.employee().id(),
                        rental.branch().id(), rental.rentalDate(),
                        rental.status().dbValue()});
        return rental.withId(rentalId);
    }

    @Override
    public List<Rental> findByCustomer(int customerId) {
        return load("r.customer_id = ?", new Object[]{customerId});
    }

    @Override
    public List<Rental> findActive() {
        return load("r.status = N'Active'", new Object[0]);
    }

    @Override
    public List<Rental> findActiveByCustomer(int customerId) {
        return load("r.status = N'Active' AND r.customer_id = ?", new Object[]{customerId});
    }

    @Override
    public void markItemReturned(int rentalItemId, LocalDate returnDate) {
        jdbc.update("UPDATE dbo.RentalItem SET return_date = ? WHERE rental_item_id = ?",
                new Object[]{returnDate, rentalItemId});
        identityMap.remove(RentalItem.class, rentalItemId);
        identityMap.removeAll(Rental.class);
    }

    @Override
    public void updateStatus(int rentalId, RentalStatus status) {
        jdbc.update("UPDATE dbo.Rental SET status = ? WHERE rental_id = ?",
                new Object[]{status.dbValue(), rentalId});
        identityMap.remove(Rental.class, rentalId);
    }

    @Override
    public void deleteOpenItems(int rentalId) {
        jdbc.update("DELETE FROM dbo.RentalItem WHERE rental_id = ? AND return_date IS NULL",
                new Object[]{rentalId});
        identityMap.removeAll(RentalItem.class);
        identityMap.remove(Rental.class, rentalId);
    }

    private List<Rental> load(String where, Object[] params) {
        String sql = SELECT + (where.isEmpty() ? "" : " WHERE " + where)
                + " ORDER BY r.rental_id, ri.rental_item_id";
        LinkedHashMap<Integer, RentalMapper.RentalBuilder> builders = new LinkedHashMap<>();
        jdbc.query(sql, params, rs -> {
            int rentalId = rs.getInt("r_id");
            RentalMapper.RentalBuilder builder = builders.get(rentalId);
            if (builder == null) {
                builder = RentalMapper.builder(rs, identityMap);
                builders.put(rentalId, builder);
            }
            RentalItem item = RentalItemMapper.map(rs, "ri_", identityMap);
            if (item != null) {
                builder.addItem(item);
            }
            return null;
        });
        List<Rental> result = new ArrayList<>();
        for (RentalMapper.RentalBuilder builder : builders.values()) {
            Rental built = builder.build();
            Rental known = identityMap.get(Rental.class, built.id());
            result.add(known != null ? known : identityMap.register(Rental.class, built.id(), built));
        }
        return result;
    }
}
