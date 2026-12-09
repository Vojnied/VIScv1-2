package cz.vsb.fei.jat.infrastructure.csv;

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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserRepositoryContractTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @Test
    void findsSeededUsers() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<User> users = unit.users().findAll();

            assertEquals(10, users.size());
            assertEquals(UserRole.ADMIN, users.get(0).role());
            assertEquals("admin", users.get(0).username());
            assertEquals(UserRole.USER, users.get(1).role());
            assertEquals(1, users.get(1).customerId());
            unit.commit();
        }
    }

    @Test
    void findsByUsernameIgnoringCase() {
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(1, unit.users().findByUsername("ADMIN").orElseThrow().id());
          unit.commit();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            assertTrue(unit.users().findByUsername("missing").isEmpty());
            unit.commit();
        }
    }

    @Test
    void insertsUserWithNextIdAndRegistersIt() {
        User saved;
        try (UnitOfWork unit = factory.createUnit()) {
            saved = unit.users().insert(new User(0, "new", "secret",
                    UserRole.USER, 2));
            assertSame(saved, unit.users().findById(saved.id()).orElseThrow());
            unit.commit();
        }

        assertEquals(11, saved.id());
        try (UnitOfWork unit = factory.createUnit()) {
            User loaded = unit.users().findByUsername("new").orElseThrow();
            assertEquals(saved, loaded);
            assertEquals(2, loaded.customerId());
        }
    }

    @Test
    void unitWithoutCommitPersistsNothing() {
        try (UnitOfWork unit = factory.createUnit()) {
            unit.users().insert(new User(0, "ghost", "secret", UserRole.USER, null));
        }

        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(10, unit.users().findAll().size());
            assertTrue(unit.users().findByUsername("ghost").isEmpty());
        }
    }

    @Test
    void readsEmployeeLinkOfAdminAccountsAndUpdatesPasswords() {
        try (UnitOfWork unit = factory.createUnit()) {
            User admin3 = unit.users().findByUsername("admin3").orElseThrow();
            assertEquals(UserRole.ADMIN, admin3.role());
            assertEquals(3, admin3.employeeId());
            assertEquals(null, unit.users().findByUsername("admin").orElseThrow().employeeId());
            assertEquals(4, unit.users().findByUsername("user4").orElseThrow().customerId());
            unit.users().updatePassword(admin3.id(), "changed");
            unit.commit();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals("changed", unit.users().findByUsername("admin3").orElseThrow().password());
        }
    }
}
