package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.AuthenticationException;
import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.UserRole;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.util.Locale;

/**
 * Login and self-registration. Passwords are stored in plain text on purpose:
 * this is a school project, not a production authentication system.
 */
public class AuthService {

    private final UnitOfWorkFactory factory;

    public AuthService(UnitOfWorkFactory factory) {
        this.factory = factory;
    }

    public User login(String username, String password) {
        String normalized = normalizeUsername(username);
        if (normalized.isEmpty() || password == null || password.isBlank()) {
            throw new AuthenticationException("Enter a username and a password");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            User user = unit.users().findByUsername(normalized)
                    .orElseThrow(() -> new AuthenticationException(
                            "Invalid username or password"));
            if (!user.password().equals(password)) {
                throw new AuthenticationException("Invalid username or password");
            }
            unit.commit();
            return user;
        }
    }

    /**
     * Creates a USER account together with its Customer row in one unit; the
     * SQL backend commits both inserts atomically, the CSV backend buffers both
     * appends until commit().
     */
    public User register(String username, String password, String firstName,
                         String lastName, String phone) {
        String normalized = normalizeUsername(username);
        if (normalized.isEmpty()) {
            throw new BusinessRuleException("Username must not be blank");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessRuleException("Password must not be blank");
        }
        String cleanFirstName = clean(firstName);
        String cleanLastName = clean(lastName);
        if (cleanFirstName == null) {
            throw new BusinessRuleException("First name must not be blank");
        }
        if (cleanLastName == null) {
            throw new BusinessRuleException("Last name must not be blank");
        }
        String cleanPhone = clean(phone);

        try (UnitOfWork unit = factory.createUnit()) {
            if (unit.users().findByUsername(normalized).isPresent()) {
                throw new AuthenticationException(
                        "Username '" + normalized + "' is already taken");
            }
            Customer customer = unit.customers().insert(
                    new Customer(0, cleanFirstName, cleanLastName, cleanPhone));
            User user = unit.users().insert(
                    new User(0, normalized, password, UserRole.USER, customer.id()));
            unit.commit();
            return user;
        }
    }

    static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
