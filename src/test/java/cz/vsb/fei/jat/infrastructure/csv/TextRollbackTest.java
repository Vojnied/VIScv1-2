package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Rollback semantics of the text (CSV) unit of work: work staged before a
 * failure is discarded, nothing reaches the files.
 */
class TextRollbackTest {

    @TempDir
    Path tempDir;

    @Test
    void stagedWorkAfterFailureIsNotPersisted() throws IOException {
        UnitOfWorkFactory factory = CsvFixture.create(tempDir);
        Path customerFile = tempDir.resolve("Customer.csv");
        byte[] before = Files.readAllBytes(customerFile);

        try (UnitOfWork unit = factory.createUnit()) {
            unit.customers().insert(new Customer(0, "First", "Insert", null));
            // a later operation of the same unit fails ...
            assertThrows(NotFoundException.class, () ->
                    unit.rentals().markItemReturned(9999, LocalDate.of(2026, 10, 1)));
        } // ... and close() without commit must discard the staged insert

        byte[] after = Files.readAllBytes(customerFile);
        assertEquals(before.length, after.length, "Customer.csv must be unchanged");
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(4, unit.customers().findAll().size());
        }
    }

    @Test
    void closeWithoutCommitRollsBackEvenAfterRollbackCall() throws IOException {
        UnitOfWorkFactory factory = CsvFixture.create(tempDir);
        Path rentalFile = tempDir.resolve("Rental.csv");
        byte[] before = Files.readAllBytes(rentalFile);

        UnitOfWork unit = factory.createUnit();
        unit.rentals().markItemReturned(1, LocalDate.of(2026, 9, 10));
        unit.rollback();
        unit.close();

        byte[] after = Files.readAllBytes(rentalFile);
        assertEquals(before.length, after.length, "Rental.csv must be unchanged");
    }
}
