package cz.vsb.fei.jat.domain;

public enum CopyCondition {
    GOOD("Good"),
    DAMAGED("Damaged"),
    RETIRED("Retired");

    private final String dbValue;

    CopyCondition(String dbValue) {
        this.dbValue = dbValue;
    }

    public String dbValue() {
        return dbValue;
    }

    public static CopyCondition fromDb(String value) {
        for (CopyCondition condition : values()) {
            if (condition.dbValue.equals(value)) {
                return condition;
            }
        }
        throw new IllegalArgumentException("Unknown copy condition: " + value);
    }
}
