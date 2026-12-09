package cz.vsb.fei.jat.domain;

/**
 * A login account. A USER account is linked to the customer it rents for
 * ({@code customerId}); an ADMIN account may be linked to the employee it
 * works as ({@code employeeId}), so rentals it creates are processed by that
 * employee.
 */
public record User(int id, String username, String password, UserRole role,
                   Integer customerId, Integer employeeId) {

    public User(int id, String username, String password, UserRole role, Integer customerId) {
        this(id, username, password, role, customerId, null);
    }

    public User withId(int id) {
        return new User(id, username, password, role, customerId, employeeId);
    }

    public User withPassword(String password) {
        return new User(id, username, password, role, customerId, employeeId);
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
