package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerRepositoryContractTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @AfterEach
    void tearDown() {
        factory = null;
    }

    @Test
    void findsAllSeededCustomers() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Customer> customers = unit.customers().findAll();

            assertEquals(4, customers.size());
            assertEquals(new Customer(1, "Jan", "Novak", "+420777111222"), customers.get(0));
            unit.commit();
        }
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        try (UnitOfWork unit = factory.createUnit()) {
            assertTrue(unit.customers().findById(999).isEmpty());
            unit.commit();
        }
    }

    @Test
    void insertsCustomerWithNextId() {
        Customer saved;
        try (UnitOfWork unit = factory.createUnit()) {
            saved = unit.customers().insert(new Customer(0, "New", "Customer", "+420123456789"));
            unit.commit();
        }

        assertEquals(5, saved.id());
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(saved, unit.customers().findById(5).orElseThrow());
        }
    }

    @Test
    void unitWithoutCommitPersistsNothing() {
        try (UnitOfWork unit = factory.createUnit()) {
            unit.customers().insert(new Customer(0, "Ghost", "Customer", null));
        }

        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(4, unit.customers().findAll().size());
        }
    }

    @Test
    void unitIsUnusableAfterClose() {
        UnitOfWork unit = factory.createUnit();
        unit.close();

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> unit.customers());
    }
}
