package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.repository.RepositoryFactory;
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
    void findsAllSeededCustomers() {
        List<Customer> customers = factory.customers().findAll();

        assertEquals(4, customers.size());
        assertEquals(new Customer(1, "Jan", "Novak", "+420777111222"), customers.get(0));
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        assertTrue(factory.customers().findById(999).isEmpty());
    }

    @Test
    void insertsCustomerWithNextId() {
        Customer saved = factory.customers().insert(
                new Customer(0, "New", "Customer", "+420123456789"));

        assertEquals(5, saved.id());
        assertEquals(saved, factory.customers().findById(5).orElseThrow());
    }
}
