package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.UserRole;
import cz.vsb.fei.jat.domain.exception.AuthenticationException;
import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.util.Locale;

//Login, registration and password change
public class AuthService {

    private final UnitOfWorkFactory factory;

    public AuthService(UnitOfWorkFactory factory) {
        this.factory = factory;
    }

    public User login(String username, String password) {
        String normalizedUsername = normalizeUsername(username);
        if (normalizedUsername.isEmpty() || password == null || password.isBlank()) {
            throw new AuthenticationException("Enter a username and a password");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            User user = unit.users().findByUsername(normalizedUsername)
                    .orElseThrow(() -> new AuthenticationException(
                            "Invalid username or password"));
            if (!user.password().equals(password)) {
                throw new AuthenticationException("Invalid username or password");
            }
            unit.commit();
            return user;
        }
    }

    //Creates a customer and its USER account
    public User register(String username, String password, String firstName,
                         String lastName, String phone) {
        String normalizedUsername = normalizeUsername(username);
        if (normalizedUsername.isEmpty()) {
            throw new BusinessRuleException("Username must not be blank");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessRuleException("Password must not be blank");
        }
        String cleanFirstName = trimToNull(firstName);
        String cleanLastName = trimToNull(lastName);
        if (cleanFirstName == null) {
            throw new BusinessRuleException("First name must not be blank");
        }
        if (cleanLastName == null) {
            throw new BusinessRuleException("Last name must not be blank");
        }
        String cleanPhone = trimToNull(phone);

        try (UnitOfWork unit = factory.createUnit()) {
            if (unit.users().findByUsername(normalizedUsername).isPresent()) {
                throw new AuthenticationException(
                        "Username '" + normalizedUsername + "' is already taken");
            }
            Customer customer = unit.customers().insert(
                    new Customer(0, cleanFirstName, cleanLastName, cleanPhone));
            User user = unit.users().insert(
                    new User(0, normalizedUsername, password, UserRole.USER, customer.id()));
            unit.commit();
            return user;
        }
    }

    public User changePassword(User actor, String currentPassword, String newPassword) {
        if (actor == null) {
            throw new AuthenticationException("Sign in first");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new BusinessRuleException("The new password must not be blank");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            User stored = unit.users().findById(actor.id())
                    .orElseThrow(() -> new AuthenticationException("The account no longer exists"));
            if (!stored.password().equals(currentPassword)) {
                throw new AuthenticationException("The current password is not correct");
            }
            if (stored.password().equals(newPassword)) {
                throw new BusinessRuleException("The new password must differ from the current one");
            }
            unit.users().updatePassword(stored.id(), newPassword);
            unit.commit();
            return stored.withPassword(newPassword);
        }
    }

    static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
