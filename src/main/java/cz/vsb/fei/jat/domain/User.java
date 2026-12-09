package cz.vsb.fei.jat.domain;

//Login account; USER is linked to a customer, ADMIN may be linked to an employee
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
