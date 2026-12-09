package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.AuthenticationException;
import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.UserRole;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;
    private AuthService service;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
        service = new AuthService(factory);
    }

    @Test
    void logsInSeededAccounts() {
        User admin = service.login("admin", "admin");
        assertEquals(UserRole.ADMIN, admin.role());
        assertEquals("admin", admin.username());

        User user = service.login("USER", "user");
        assertEquals(UserRole.USER, user.role());
        assertEquals(1, user.customerId());
    }

    @Test
    void rejectsWrongCredentials() {
        assertThrows(AuthenticationException.class, () -> service.login("admin", "wrong"));
        assertThrows(AuthenticationException.class, () -> service.login("missing", "admin"));
        assertThrows(AuthenticationException.class, () -> service.login(" ", "admin"));
    }

    @Test
    void registrationCreatesCustomerAndUserInOneUnit() {
        User user = service.register("NewUser", "secret", "New", "Customer",
                "+420123456789");

        assertEquals(11, user.id());
        assertEquals("newuser", user.username());
        assertEquals(UserRole.USER, user.role());
        assertNotNull(user.customerId());

        try (UnitOfWork unit = factory.createUnit()) {
            Customer customer = unit.customers().findById(user.customerId()).orElseThrow();
            assertEquals("New", customer.firstName());
            assertEquals("Customer", customer.lastName());
            assertEquals(11, unit.users().findAll().size());
        }

        User logged = service.login("newuser", "secret");
        assertEquals(user.id(), logged.id());
    }

    @Test
    void rejectsDuplicateUsernameIgnoringCase() {
        assertThrows(AuthenticationException.class,
                () -> service.register("Admin", "secret", "A", "B", null));
    }

    @Test
    void rejectsBlankRegistrationFields() {
        assertThrows(BusinessRuleException.class,
                () -> service.register(" ", "secret", "A", "B", null));
        assertThrows(BusinessRuleException.class,
                () -> service.register("new", " ", "A", "B", null));
        assertThrows(BusinessRuleException.class,
                () -> service.register("new", "secret", " ", "B", null));
        assertThrows(BusinessRuleException.class,
                () -> service.register("new", "secret", "A", "", null));
    }

    @Test
    void changesPasswordAfterCheckingTheCurrentOne() {
        User user = service.login("user2", "user");

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(user, "wrong", "secret"));
        assertThrows(cz.vsb.fei.jat.domain.BusinessRuleException.class,
                () -> service.changePassword(user, "user", "user"));
        assertThrows(cz.vsb.fei.jat.domain.BusinessRuleException.class,
                () -> service.changePassword(user, "user", " "));

        User changed = service.changePassword(user, "user", "secret");
        assertEquals("secret", changed.password());
        assertEquals(user.id(), service.login("user2", "secret").id());
        assertThrows(AuthenticationException.class, () -> service.login("user2", "user"));
    }

    @Test
    void seededAccountsExistForEveryCustomerAndEmployee() {
        for (int id = 1; id <= 4; id++) {
            assertEquals(id, service.login("user" + id, "user").customerId());
            assertEquals(id, service.login("admin" + id, "admin").employeeId());
        }
    }
}
