package cz.vsb.fei.jat.infrastructure.csv;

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
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvRentalRepositoryTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @Test
    void loadsRentalTreeWithItems() {
        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = unit.rentals().findById(2).orElseThrow();

            assertEquals(RentalStatus.COMPLETED, rental.status());
            assertEquals(2, rental.items().size());
            assertEquals(new BigDecimal("9.00"), rental.totalPrice());
            assertEquals("Eva Kralova", rental.customer().firstName() + " "
                    + rental.customer().lastName());
            assertEquals("Inception", rental.items().get(0).copy().movie().title());
            assertTrue(rental.items().get(0).isReturned());
            unit.commit();
        }
    }

    @Test
    void findsActiveAndCustomerRentals() {
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(1, unit.rentals().findActive().size());
            assertEquals(1, unit.rentals().findByCustomer(2).size());
            assertEquals(2, unit.rentals().findAll().size());
            unit.commit();
        }
    }

    @Test
    void insertsHeaderAndItemsAsIndividualInserts() {
        Rental saved;
        try (UnitOfWork unit = factory.createUnit()) {
            Rental header = new Rental(
                    0,
                    unit.customers().findById(1).orElseThrow(),
                    unit.employees().findById(1).orElseThrow(),
                    unit.branches().findById(1).orElseThrow(),
                    LocalDate.of(2026, 9, 20),
                    RentalStatus.ACTIVE,
                    List.of());
            Rental savedHeader = unit.rentals().insert(header);
            RentalItem savedItem = unit.rentalItems().insert(savedHeader.id(), new RentalItem(
                    0,
                    unit.copies().findById(2).orElseThrow(),
                    LocalDate.of(2026, 9, 27),
                    null,
                    new BigDecimal("4.50")));
            saved = new Rental(savedHeader.id(), savedHeader.customer(),
                    savedHeader.employee(), savedHeader.branch(), savedHeader.rentalDate(),
                    savedHeader.status(), List.of(savedItem));
            unit.commit();
        }

        assertEquals(3, saved.id());
        assertEquals(4, saved.items().get(0).id());
        try (UnitOfWork unit = factory.createUnit()) {
            Rental reloaded = unit.rentals().findById(3).orElseThrow();
            assertEquals(LocalDate.of(2026, 9, 20), reloaded.rentalDate());
            assertEquals(1, reloaded.items().size());
            assertEquals(2, reloaded.items().get(0).copy().id());
        }
    }

    @Test
    void marksItemReturnedAndUpdatesStatus() {
        try (UnitOfWork unit = factory.createUnit()) {
            unit.rentals().markItemReturned(1, LocalDate.of(2026, 9, 10));
            unit.rentals().updateStatus(1, RentalStatus.COMPLETED);
            unit.commit();
        }

        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = unit.rentals().findById(1).orElseThrow();
            assertEquals(LocalDate.of(2026, 9, 10), rental.items().get(0).returnDate());
            assertEquals(RentalStatus.COMPLETED, rental.status());
        }
    }

    @Test
    void deletesOpenItemsOfCancelledRental() {
        try (UnitOfWork unit = factory.createUnit()) {
            unit.rentals().deleteOpenItems(1);
            unit.commit();
        }

        try (UnitOfWork unit = factory.createUnit()) {
            assertTrue(unit.rentals().findById(1).orElseThrow().items().isEmpty());
            assertTrue(unit.copies().isAvailable(1));
            assertFalse(unit.rentals().findAll().isEmpty());
        }
    }
}
