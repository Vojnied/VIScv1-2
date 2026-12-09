package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import cz.vsb.fei.jat.support.TestUsers;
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

    private UnitOfWorkFactory factory;
    private RentalService service;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
        service = new RentalService(factory, CLOCK);
    }

    private boolean copyAvailable(int copyId) {
        try (UnitOfWork unit = factory.createUnit()) {
            boolean available = unit.copies().isAvailable(copyId);
            unit.commit();
            return available;
        }
    }

    @Test
    void rentsAvailableCopiesForSevenDays() {
        Rental rental = service.rent(TestUsers.ADMIN, 1, 2, List.of(2, 4));

        assertEquals(3, rental.id());
        assertEquals(LocalDate.of(2026, 10, 1), rental.rentalDate());
        assertEquals(RentalStatus.ACTIVE, rental.status());
        assertEquals("Ostrava", rental.branch().name());
        assertEquals(2, rental.items().size());
        assertEquals(LocalDate.of(2026, 10, 8), rental.items().get(0).dueDate());
        assertEquals(new BigDecimal("4.50"), rental.items().get(0).price());
        assertEquals(new BigDecimal("9.00"), rental.totalPrice());
        assertEquals(2, activeCount());
    }

    private int activeCount() {
        try (UnitOfWork unit = factory.createUnit()) {
            return unit.rentals().findActive().size();
        }
    }

    @Test
    void rejectsCopyThatIsAlreadyRented() {
        assertThrows(BusinessRuleException.class, () -> service.rent(TestUsers.ADMIN, 1, 1, List.of(1)));
    }

    @Test
    void rejectsDamagedOrRetiredCopy() {
        assertThrows(BusinessRuleException.class, () -> service.rent(TestUsers.ADMIN, 1, 1, List.of(3)));
        assertThrows(BusinessRuleException.class, () -> service.rent(TestUsers.ADMIN, 1, 1, List.of(6)));
    }

    @Test
    void rejectsDuplicateCopies() {
        assertThrows(BusinessRuleException.class, () -> service.rent(TestUsers.ADMIN, 1, 1, List.of(2, 2)));
    }

    @Test
    void rejectsEmptyCopySelection() {
        assertThrows(BusinessRuleException.class, () -> service.rent(TestUsers.ADMIN, 1, 1, List.of()));
    }

    @Test
    void rejectsUnknownCustomerEmployeeOrCopy() {
        assertThrows(NotFoundException.class, () -> service.rent(TestUsers.ADMIN, 999, 1, List.of(2)));
        assertThrows(NotFoundException.class, () -> service.rent(TestUsers.ADMIN, 1, 999, List.of(2)));
        assertThrows(NotFoundException.class, () -> service.rent(TestUsers.ADMIN, 1, 1, List.of(999)));
    }

    @Test
    void returningLastOpenItemCompletesRentalAndFreesCopy() {
        RentalItem returned = service.returnItem(TestUsers.ADMIN, 1);

        assertEquals(LocalDate.of(2026, 10, 1), returned.returnDate());
        assertEquals(RentalStatus.COMPLETED, service.getRental(TestUsers.ADMIN, 1).status());
        assertTrue(copyAvailable(1));
        assertTrue(service.listActiveRentals(TestUsers.ADMIN).isEmpty());
    }

    @Test
    void rentalStaysActiveUntilEveryItemIsReturned() {
        Rental rental = service.rent(TestUsers.ADMIN, 1, 1, List.of(2, 4));

        service.returnItem(TestUsers.ADMIN, rental.items().get(0).id());
        assertEquals(RentalStatus.ACTIVE, service.getRental(TestUsers.ADMIN, rental.id()).status());

        service.returnItem(TestUsers.ADMIN, rental.items().get(1).id());
        assertEquals(RentalStatus.COMPLETED, service.getRental(TestUsers.ADMIN, rental.id()).status());
    }

    @Test
    void rejectsReturningAnAlreadyReturnedItem() {
        assertThrows(BusinessRuleException.class, () -> service.returnItem(TestUsers.ADMIN, 2));
    }

    @Test
    void rejectsReturningUnknownItem() {
        assertThrows(NotFoundException.class, () -> service.returnItem(TestUsers.ADMIN, 999));
    }

    @Test
    void cancellingRentalRemovesOpenItemsAndFreesCopies() {
        service.cancelRental(TestUsers.ADMIN, 1);

        Rental rental = service.getRental(TestUsers.ADMIN, 1);
        assertEquals(RentalStatus.CANCELLED, rental.status());
        assertTrue(rental.items().isEmpty());
        assertTrue(copyAvailable(1));
    }

    @Test
    void rejectsCancellingNonActiveRental() {
        assertThrows(BusinessRuleException.class, () -> service.cancelRental(TestUsers.ADMIN, 2));
    }

    @Test
    void validatesCustomerWhenListingHistory() {
        assertThrows(NotFoundException.class, () -> service.rentalHistory(TestUsers.ADMIN, 999));
        assertEquals(1, service.rentalHistory(TestUsers.ADMIN, 1).size());
    }

    @Test
    void userSeesOnlyOwnActiveRentals() {
        assertEquals(1, service.listActiveRentals(TestUsers.user(1)).size());
        assertTrue(service.listActiveRentals(TestUsers.user(2)).isEmpty());
    }

    @Test
    void userCanRentOnlyForOwnCustomer() {
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.rent(TestUsers.user(1), 2, 2, List.of(2)));
        Rental rental = service.rent(TestUsers.user(1), 1, 2, List.of(2));
        assertEquals(1, rental.customer().id());
    }

    @Test
    void userCannotTouchAnotherCustomersRentals() {
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.returnItem(TestUsers.user(2), 1));
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.cancelRental(TestUsers.user(2), 1));
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.getRental(TestUsers.user(2), 1));
    }

    @Test
    void userHistoryIsLimitedToOwnCustomer() {
        assertEquals(1, service.rentalHistory(TestUsers.user(1), 1).size());
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.rentalHistory(TestUsers.user(1), 2));
    }

    @Test
    void selfServiceRentalIsProcessedByStaffOfTheChosenBranch() {
        Rental rental = service.rentAtBranch(TestUsers.user(1), 1, 2, List.of(5, 9));

        assertEquals("Olomouc", rental.branch().name());
        assertEquals(3, rental.employee().id());
        assertEquals(2, rental.items().size());
        assertEquals(RentalStatus.ACTIVE, rental.status());
    }

    @Test
    void selfServiceRentalRejectsCopiesFromAnotherBranch() {
        assertThrows(BusinessRuleException.class,
                () -> service.rentAtBranch(TestUsers.user(1), 1, 1, List.of(2, 5)));
        assertTrue(copyAvailable(2));
        assertThrows(NotFoundException.class,
                () -> service.rentAtBranch(TestUsers.user(1), 1, 99, List.of(2)));
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.rentAtBranch(TestUsers.user(1), 2, 1, List.of(2)));
    }

    @Test
    void listsBranchesAndUsesTheServiceClock() {
        assertEquals(2, service.listBranches().size());
        assertEquals(LocalDate.of(2026, 10, 1), service.today());
    }

    @Test
    void linkedAdministratorRentsAsTheirOwnEmployee() {
        Rental rental = service.rent(TestUsers.employeeAdmin(3), 2, 3, List.of(5));
        assertEquals(3, rental.employee().id());
        assertEquals("Olomouc", rental.branch().name());

        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.rent(TestUsers.employeeAdmin(3), 2, 1, List.of(2)));
        assertEquals(3, service.employeeOf(TestUsers.employeeAdmin(3)).orElseThrow().id());
        assertTrue(service.employeeOf(TestUsers.ADMIN).isEmpty());
    }

    @Test
    void returningADamagedCopyTakesItOutOfCirculation() {
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.returnItem(TestUsers.user(1), 1, true));

        service.returnItem(TestUsers.ADMIN, 1, true);

        assertTrue(!copyAvailable(1));
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(cz.vsb.fei.jat.domain.CopyCondition.DAMAGED,
                    unit.copies().findById(1).orElseThrow().condition());
            assertEquals(RentalStatus.COMPLETED, unit.rentals().findById(1).orElseThrow().status());
        }
    }
}
