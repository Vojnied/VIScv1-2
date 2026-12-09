package cz.vsb.fei.jat.domain;

public record User(int id, String username, String password, UserRole role,
                   Integer customerId) {

    public User withId(int id) {
        return new User(id, username, password, role, customerId);
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
