package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

class IdentityMapCsvTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @Test
    void findByIdTwiceReturnsTheSameInstance() {
        try (UnitOfWork unit = factory.createUnit()) {
            assertSame(unit.customers().findById(1).orElseThrow(),
                    unit.customers().findById(1).orElseThrow());
            assertSame(unit.rentals().findById(1).orElseThrow(),
                    unit.rentals().findById(1).orElseThrow());
            unit.commit();
        }
    }

    @Test
    void sharedParentsAreCanonicalAcrossRepositories() {
        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = unit.rentals().findById(1).orElseThrow();

            assertSame(rental.customer(), unit.customers().findById(1).orElseThrow());
            assertSame(rental.employee(), unit.employees().findById(1).orElseThrow());
            assertSame(rental.branch(), unit.branches().findById(1).orElseThrow());

            RentalItem item = rental.items().get(0);
            assertSame(item.copy(), unit.copies().findById(1).orElseThrow());
            assertSame(item.copy().movie(), unit.movies().findById(1).orElseThrow());
            unit.commit();
        }
    }

    @Test
    void twoRentalsOfTheSameCustomerShareTheCustomerInstance() {
        try (UnitOfWork unit = factory.createUnit()) {
            unit.rentals().insert(new Rental(
                    0,
                    unit.customers().findById(1).orElseThrow(),
                    unit.employees().findById(1).orElseThrow(),
                    unit.branches().findById(1).orElseThrow(),
                    LocalDate.of(2026, 9, 20),
                    RentalStatus.ACTIVE,
                    List.of()));
            unit.commit();
        }

        try (UnitOfWork unit = factory.createUnit()) {
            List<Rental> rentals = unit.rentals().findByCustomer(1);

            assertEquals(2, rentals.size());
            assertSame(rentals.get(0).customer(), rentals.get(1).customer());
            unit.commit();
        }
    }

    @Test
    void copiesOfTheSameMovieShareTheMovieInstance() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<MovieCopy> copies = unit.copies().findByMovie(1);

            assertEquals(3, copies.size());
            assertSame(copies.get(0).movie(), copies.get(1).movie());
            assertSame(copies.get(1).movie(), copies.get(2).movie());
            unit.commit();
        }
    }

    @Test
    void differentUnitsReturnDifferentInstances() {
        Customer first;
        Customer second;
        try (UnitOfWork unit = factory.createUnit()) {
            first = unit.customers().findById(1).orElseThrow();
            unit.commit();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            second = unit.customers().findById(1).orElseThrow();
            unit.commit();
        }

        assertNotSame(first, second);
    }

    @Test
    void insertRegistersTheReturnedInstance() {
        try (UnitOfWork unit = factory.createUnit()) {
            Customer saved = unit.customers().insert(new Customer(0, "Cache", "Hit", null));

            assertSame(saved, unit.customers().findById(saved.id()).orElseThrow());
            unit.commit();
        }
    }

    @Test
    void updateInvalidatesTheCachedRentalAggregate() {
        try (UnitOfWork unit = factory.createUnit()) {
            Rental before = unit.rentals().findById(1).orElseThrow();
            RentalItem itemBefore = before.items().get(0);

            unit.rentals().markItemReturned(itemBefore.id(), LocalDate.of(2026, 9, 10));
            Rental after = unit.rentals().findById(1).orElseThrow();
            assertNotSame(before, after);
            assertNotSame(itemBefore, after.items().get(0));

            unit.rentals().updateStatus(1, RentalStatus.COMPLETED);
            assertNotSame(after, unit.rentals().findById(1).orElseThrow());
            unit.commit();
        }
    }
}
