package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.repository.RepositoryFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvRentalRepositoryTest {

    @TempDir
    Path tempDir;

    private RepositoryFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @AfterEach
    void tearDown() {
        factory.close();
    }

    @Test
    void loadsRentalTreeWithItems() {
        Rental rental = factory.rentals().findById(2).orElseThrow();

        assertEquals(RentalStatus.COMPLETED, rental.status());
        assertEquals(2, rental.items().size());
        assertEquals(new BigDecimal("9.00"), rental.totalPrice());
        assertEquals("Eva Kralova", rental.customer().firstName() + " "
                + rental.customer().lastName());
        assertEquals("Inception", rental.items().get(0).copy().movie().title());
        assertTrue(rental.items().get(0).isReturned());
    }

    @Test
    void findsActiveAndCustomerRentals() {
        assertEquals(1, factory.rentals().findActive().size());
        assertEquals(1, factory.rentals().findByCustomer(2).size());
        assertEquals(2, factory.rentals().findAll().size());
    }

    @Test
    void insertsRentalAndItems() {
        Rental rental = new Rental(
                0,
                factory.customers().findById(1).orElseThrow(),
                factory.employees().findById(1).orElseThrow(),
                factory.branches().findById(1).orElseThrow(),
                LocalDate.of(2026, 9, 20),
                RentalStatus.ACTIVE,
                List.of(new RentalItem(
                        0,
                        factory.copies().findById(2).orElseThrow(),
                        LocalDate.of(2026, 9, 27),
                        null,
                        new BigDecimal("4.50"))));

        Rental saved = factory.rentals().insert(rental);

        assertEquals(3, saved.id());
        assertEquals(4, saved.items().get(0).id());
        Rental reloaded = factory.rentals().findById(3).orElseThrow();
        assertEquals(LocalDate.of(2026, 9, 20), reloaded.rentalDate());
        assertEquals(1, reloaded.items().size());
        assertEquals(2, reloaded.items().get(0).copy().id());
    }

    @Test
    void marksItemReturnedAndUpdatesStatus() {
        factory.rentals().markItemReturned(1, LocalDate.of(2026, 9, 10));
        factory.rentals().updateStatus(1, RentalStatus.COMPLETED);

        Rental rental = factory.rentals().findById(1).orElseThrow();
        assertEquals(LocalDate.of(2026, 9, 10), rental.items().get(0).returnDate());
        assertEquals(RentalStatus.COMPLETED, rental.status());
    }

    @Test
    void deletesOpenItemsOfCancelledRental() {
        factory.rentals().deleteOpenItems(1);

        assertTrue(factory.rentals().findById(1).orElseThrow().items().isEmpty());
        assertTrue(factory.copies().isAvailable(1));
    }
}
