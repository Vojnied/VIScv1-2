package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.repository.RepositoryFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerServiceTest {

    @TempDir
    Path tempDir;

    private RepositoryFactory factory;
    private CustomerService service;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
        service = new CustomerService(factory.customers());
    }

    @AfterEach
    void tearDown() {
        factory.close();
    }

    @Test
    void registersValidCustomer() {
        Customer saved = service.registerCustomer(
                new Customer(0, "New", "Customer", "+420123456789"));

        assertEquals(5, saved.id());
        assertEquals(saved, service.getCustomer(5));
        assertEquals(5, service.listCustomers().size());
    }

    @Test
    void rejectsBlankNames() {
        assertThrows(BusinessRuleException.class, () -> service.registerCustomer(
                new Customer(0, " ", "Customer", null)));
        assertThrows(BusinessRuleException.class, () -> service.registerCustomer(
                new Customer(0, "New", "", null)));
    }

    @Test
    void rejectsBlankPhoneInsteadOfNull() {
        assertThrows(BusinessRuleException.class, () -> service.registerCustomer(
                new Customer(0, "New", "Customer", "   ")));
    }

    @Test
    void unknownCustomerThrows() {
        assertThrows(NotFoundException.class, () -> service.getCustomer(999));
    }
}
