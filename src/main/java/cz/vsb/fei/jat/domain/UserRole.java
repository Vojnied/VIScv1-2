package cz.vsb.fei.jat.domain;

public enum UserRole {
    ADMIN("ADMIN"),
    USER("USER");

    private final String dbValue;

    UserRole(String dbValue) {
        this.dbValue = dbValue;
    }

    public String dbValue() {
        return dbValue;
    }

    public static UserRole fromDb(String value) {
        for (UserRole role : values()) {
            if (role.dbValue.equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown user role: " + value);
    }
}
