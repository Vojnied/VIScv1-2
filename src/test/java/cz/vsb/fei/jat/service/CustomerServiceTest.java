package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.exception.AccessDeniedException;
import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import cz.vsb.fei.jat.support.TestUsers;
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

    private UnitOfWorkFactory factory;
    private CustomerService service;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
        service = new CustomerService(factory);
    }

    @Test
    void registersValidCustomer() {
        Customer saved = service.registerCustomer(TestUsers.ADMIN,
                new Customer(0, "New", "Customer", "+420123456789"));

        assertEquals(5, saved.id());
        assertEquals(saved, service.getCustomer(TestUsers.ADMIN, 5));
        assertEquals(5, service.listCustomers(TestUsers.ADMIN).size());
    }

    @Test
    void rejectsBlankNames() {
        assertThrows(BusinessRuleException.class, () -> service.registerCustomer(TestUsers.ADMIN,
                new Customer(0, " ", "Customer", null)));
        assertThrows(BusinessRuleException.class, () -> service.registerCustomer(TestUsers.ADMIN,
                new Customer(0, "New", "", null)));
    }

    @Test
    void rejectsBlankPhoneInsteadOfNull() {
        assertThrows(BusinessRuleException.class, () -> service.registerCustomer(TestUsers.ADMIN,
                new Customer(0, "New", "Customer", "   ")));
    }

    @Test
    void unknownCustomerThrows() {
        assertThrows(NotFoundException.class,
                () -> service.getCustomer(TestUsers.ADMIN, 999));
    }

    @Test
    void rejectsCustomerListForUserRole() {
        assertThrows(AccessDeniedException.class,
                () -> service.listCustomers(TestUsers.user(1)));
    }

    @Test
    void customerEditsOwnProfileAndAdminAnyProfile() {
        service.updateCustomer(TestUsers.user(2),
                new cz.vsb.fei.jat.domain.Customer(2, "Eva", "Novotna", "+420111222333"));
        cz.vsb.fei.jat.domain.Customer saved = service.getCustomer(TestUsers.ADMIN, 2);
        assertEquals("Novotna", saved.lastName());
        assertEquals("+420111222333", saved.phone());

        service.updateCustomer(TestUsers.ADMIN,
                new cz.vsb.fei.jat.domain.Customer(3, "Petr", "Svoboda", null));
        assertEquals(null, service.getCustomer(TestUsers.ADMIN, 3).phone());

        assertThrows(AccessDeniedException.class,
                () -> service.updateCustomer(TestUsers.user(2),
                        new cz.vsb.fei.jat.domain.Customer(1, "X", "Y", null)));
        assertThrows(BusinessRuleException.class,
                () -> service.updateCustomer(TestUsers.user(2),
                        new cz.vsb.fei.jat.domain.Customer(2, " ", "Y", null)));
        assertThrows(NotFoundException.class,
                () -> service.updateCustomer(TestUsers.ADMIN,
                        new cz.vsb.fei.jat.domain.Customer(99, "X", "Y", null)));
    }
}
