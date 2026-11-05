package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.NotFoundException;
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
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RentalServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-10-01T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private RepositoryFactory factory;
    private RentalService service;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
        service = new RentalService(
                factory.rentals(), factory.customers(), factory.employees(),
                factory.copies(), factory.transactions(), CLOCK);
    }

    @AfterEach
    void tearDown() {
        factory.close();
    }

    @Test
    void rentsAvailableCopiesForSevenDays() {
        Rental rental = service.rent(1, 2, List.of(2, 4));

        assertEquals(3, rental.id());
        assertEquals(LocalDate.of(2026, 10, 1), rental.rentalDate());
        assertEquals(RentalStatus.ACTIVE, rental.status());
        assertEquals("Ostrava", rental.branch().name());
        assertEquals(2, rental.items().size());
        assertEquals(LocalDate.of(2026, 10, 8), rental.items().get(0).dueDate());
        assertEquals(new BigDecimal("4.50"), rental.items().get(0).price());
        assertEquals(new BigDecimal("9.00"), rental.totalPrice());
        assertEquals(2, factory.rentals().findActive().size());
    }

    @Test
    void rejectsCopyThatIsAlreadyRented() {
        assertThrows(BusinessRuleException.class, () -> service.rent(1, 1, List.of(1)));
    }

    @Test
    void rejectsDamagedOrRetiredCopy() {
        assertThrows(BusinessRuleException.class, () -> service.rent(1, 1, List.of(3)));
        assertThrows(BusinessRuleException.class, () -> service.rent(1, 1, List.of(6)));
    }

    @Test
    void rejectsDuplicateCopies() {
        assertThrows(BusinessRuleException.class, () -> service.rent(1, 1, List.of(2, 2)));
    }

    @Test
    void rejectsEmptyCopySelection() {
        assertThrows(BusinessRuleException.class, () -> service.rent(1, 1, List.of()));
    }

    @Test
    void rejectsUnknownCustomerEmployeeOrCopy() {
        assertThrows(NotFoundException.class, () -> service.rent(999, 1, List.of(2)));
        assertThrows(NotFoundException.class, () -> service.rent(1, 999, List.of(2)));
        assertThrows(NotFoundException.class, () -> service.rent(1, 1, List.of(999)));
    }

    @Test
    void returningLastOpenItemCompletesRentalAndFreesCopy() {
        RentalItem returned = service.returnItem(1);

        assertEquals(LocalDate.of(2026, 10, 1), returned.returnDate());
        assertEquals(RentalStatus.COMPLETED, service.getRental(1).status());
        assertTrue(factory.copies().isAvailable(1));
        assertTrue(service.listActiveRentals().isEmpty());
    }

    @Test
    void rentalStaysActiveUntilEveryItemIsReturned() {
        Rental rental = service.rent(1, 1, List.of(2, 4));

        service.returnItem(rental.items().get(0).id());
        assertEquals(RentalStatus.ACTIVE, service.getRental(rental.id()).status());

        service.returnItem(rental.items().get(1).id());
        assertEquals(RentalStatus.COMPLETED, service.getRental(rental.id()).status());
    }

    @Test
    void rejectsReturningAnAlreadyReturnedItem() {
        assertThrows(BusinessRuleException.class, () -> service.returnItem(2));
    }

    @Test
    void rejectsReturningUnknownItem() {
        assertThrows(NotFoundException.class, () -> service.returnItem(999));
    }

    @Test
    void cancellingRentalRemovesOpenItemsAndFreesCopies() {
        service.cancelRental(1);

        Rental rental = service.getRental(1);
        assertEquals(RentalStatus.CANCELLED, rental.status());
        assertTrue(rental.items().isEmpty());
        assertTrue(factory.copies().isAvailable(1));
    }

    @Test
    void rejectsCancellingNonActiveRental() {
        assertThrows(BusinessRuleException.class, () -> service.cancelRental(2));
    }

    @Test
    void validatesCustomerWhenListingHistory() {
        assertThrows(NotFoundException.class, () -> service.rentalHistory(999));
        assertEquals(1, service.rentalHistory(1).size());
    }
}
