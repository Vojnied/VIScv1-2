package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A rental row is repeated once per item, so the repository first collects a
 * builder per rental id and only builds the immutable Rental after the loop.
 */
public final class RentalMapper {

    private RentalMapper() {
    }

    public static RentalBuilder builder(ResultSet rs, IdentityMap identityMap) throws SQLException {
        return new RentalBuilder(
                rs.getInt("r_id"),
                CustomerMapper.map(rs, "c_", identityMap),
                EmployeeMapper.map(rs, "e_", identityMap),
                BranchMapper.map(rs, "rb_", identityMap),
                rs.getObject("r_rental_date", LocalDate.class),
                RentalStatus.fromDb(rs.getString("r_status")));
    }

    public static Rental map(ResultSet rs, List<RentalItem> items, IdentityMap identityMap)
            throws SQLException {
        return builder(rs, identityMap).build(items);
    }

    public static final class RentalBuilder {

        private final int id;
        private final Customer customer;
        private final Employee employee;
        private final RentalBranch branch;
        private final LocalDate rentalDate;
        private final RentalStatus status;
        private final List<RentalItem> items = new ArrayList<>();

        private RentalBuilder(int id, Customer customer, Employee employee,
                              RentalBranch branch, LocalDate rentalDate, RentalStatus status) {
            this.id = id;
            this.customer = customer;
            this.employee = employee;
            this.branch = branch;
            this.rentalDate = rentalDate;
            this.status = status;
        }

        public void addItem(RentalItem item) {
            items.add(item);
        }

        public Rental build() {
            return build(items);
        }

        private Rental build(List<RentalItem> items) {
            return new Rental(id, customer, employee, branch, rentalDate, status, items);
        }
    }
}
