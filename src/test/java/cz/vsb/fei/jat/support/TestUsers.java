package cz.vsb.fei.jat.support;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.UserRole;

/**
 * User objects for service tests that do not need the authentication backend.
 */
public final class TestUsers {

    public static final User ADMIN =
            new User(1, "admin", "admin", UserRole.ADMIN, null);

    private TestUsers() {
    }

    public static User user(int customerId) {
        return new User(100 + customerId, "user" + customerId, "user",
                UserRole.USER, customerId);
    }

    /** An administrator account linked to (working as) the given employee. */
    public static User employeeAdmin(int employeeId) {
        return new User(200 + employeeId, "admin" + employeeId, "admin",
                UserRole.ADMIN, null, employeeId);
    }
}
