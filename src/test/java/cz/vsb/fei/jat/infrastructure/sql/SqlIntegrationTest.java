package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Optional read-only check against a real SQL Server. Run with
 * -Dsql.test=true. Asserts the shape of the joined reads instead of exact
 * seed rows, so it works with any populated MovieRental database.
 */
class SqlIntegrationTest {

    @BeforeAll
    static void requireOptIn() {
        Assumptions.assumeTrue(Boolean.getBoolean("sql.test"),
                "Set -Dsql.test=true to run SQL integration tests");
    }

    @Test
    void readsJoinedData() {
        AppConfig config = AppConfig.load();
        UnitOfWorkFactory factory = new SqlUnitOfWorkFactory(config);
        try (UnitOfWork unit = factory.createUnit()) {
            List<Customer> customers = unit.customers().findAll();
            assertFalse(customers.isEmpty());
            assertNotNull(customers.get(0).firstName());

            List<Movie> movies = unit.movies().findAll();
            assertFalse(movies.isEmpty());

            MovieDetail detail = unit.movies().findDetail(movies.get(0).id()).orElseThrow();
            assertEquals(movies.get(0).id(), detail.movie().id());
            assertFalse(detail.actors().isEmpty());
            assertFalse(detail.genres().isEmpty());
            assertEquals(detail.actors().size(),
                    detail.actors().stream().map(Actor::id).distinct().count(),
                    "cast must be de-duplicated");
            assertEquals(detail.genres().size(),
                    detail.genres().stream().map(Genre::id).distinct().count(),
                    "genres must be de-duplicated");

            List<Rental> rentals = unit.rentals().findAll();
            assertFalse(rentals.isEmpty());
            for (Rental rental : rentals) {
                assertNotNull(rental.customer());
                assertNotNull(rental.employee());
                assertNotNull(rental.branch());
                assertNotNull(rental.rentalDate());
                assertNotNull(rental.status());
                for (RentalItem item : rental.items()) {
                    assertNotNull(item.copy());
                    assertNotNull(item.copy().movie());
                    assertNotNull(item.copy().branch());
                    assertNotNull(item.dueDate());
                    assertNotNull(item.price());
                }
            }
            List<Integer> itemIds = rentals.stream()
                    .flatMap(rental -> rental.items().stream())
                    .map(RentalItem::id)
                    .collect(Collectors.toList());
            assertEquals(itemIds.size(), itemIds.stream().distinct().count(),
                    "each item row must be loaded once");
            unit.commit();
        }
    }

    @Test
    void cachedFindByIdIssuesNoQuery() {
        AppConfig config = AppConfig.load();
        UnitOfWorkFactory factory = new SqlUnitOfWorkFactory(config);
        try (UnitOfWork unit = factory.createUnit()) {
            SqlUnitOfWork sql = (SqlUnitOfWork) unit;
            List<Customer> customers = unit.customers().findAll();
            assertFalse(customers.isEmpty());
            int id = customers.get(0).id();
            long before = sql.queryCount();

            Customer again = unit.customers().findById(id).orElseThrow();

            assertSame(customers.get(0), again);
            assertEquals(before, sql.queryCount(), "a cache hit must not issue a query");
            unit.commit();
        }
    }

    @Test
    void repositoriesShareCanonicalParentInstances() {
        AppConfig config = AppConfig.load();
        UnitOfWorkFactory factory = new SqlUnitOfWorkFactory(config);
        try (UnitOfWork unit = factory.createUnit()) {
            List<Rental> rentals = unit.rentals().findAll();
            assertFalse(rentals.isEmpty());
            for (Rental rental : rentals) {
                assertSame(rental.customer(),
                        unit.customers().findById(rental.customer().id()).orElseThrow());
                assertSame(rental.employee(),
                        unit.employees().findById(rental.employee().id()).orElseThrow());
                assertSame(rental.branch(),
                        unit.branches().findById(rental.branch().id()).orElseThrow());
                for (RentalItem item : rental.items()) {
                    assertSame(item.copy(),
                            unit.copies().findById(item.copy().id()).orElseThrow());
                    assertSame(item.copy().movie(),
                            unit.movies().findById(item.copy().movie().id()).orElseThrow());
                }
            }
            unit.commit();
        }
    }
}
