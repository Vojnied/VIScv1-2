package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Optional check that two repositories obtained from one unit of work share
 * the same underlying connection. Proven (data-agnostically) by referencing an
 * uncommitted customer row in the rental header insert of the same unit: the
 * foreign key constraint can only be satisfied when both inserts run on one
 * connection, because the customer row is not committed. Everything is rolled
 * back afterwards. Requires a populated MovieRental database with the schema
 * foreign keys; run with -Dsql.test=true.
 */
class SqlSharedConnectionTest {

    @BeforeAll
    static void requireOptIn() {
        Assumptions.assumeTrue(Boolean.getBoolean("sql.test"),
                "Set -Dsql.test=true to run SQL integration tests");
    }

    @Test
    void repositoriesOfOneUnitReferenceEachOthersUncommittedWrites() {
        AppConfig config = AppConfig.load();
        UnitOfWorkFactory factory = new SqlUnitOfWorkFactory(config);
        Customer customer;
        try (UnitOfWork unit = factory.createUnit()) {
            customer = unit.customers().insert(new Customer(0, "UoW", "Sharing", null));

            List<RentalBranch> branches = unit.branches().findAll();
            assertFalse(branches.isEmpty());
            List<cz.vsb.fei.jat.domain.Employee> employees = unit.employees().findAll();
            assertFalse(employees.isEmpty());

            // The FK check can only pass if this connection sees the
            // uncommitted customer row -> shared connection proven.
            Rental header = new Rental(0, customer, employees.get(0), branches.get(0),
                    LocalDate.now(), RentalStatus.ACTIVE, List.of());
            unit.rentals().insert(header);

            assertTrue(unit.customers().findById(customer.id()).isPresent(),
                    "the unit must see its own uncommitted write");
            unit.rollback();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            assertFalse(unit.customers().findById(customer.id()).isPresent(),
                    "rollback must have removed the rows");
        }
    }
}
