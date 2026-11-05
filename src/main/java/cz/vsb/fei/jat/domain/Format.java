package cz.vsb.fei.jat.domain;

public enum Format {
    DVD("DVD"),
    BLU_RAY("Blu-ray"),
    VHS("VHS");

    private final String dbValue;

    Format(String dbValue) {
        this.dbValue = dbValue;
    }

    public String dbValue() {
        return dbValue;
    }

    public static Format fromDb(String value) {
        for (Format format : values()) {
            if (format.dbValue.equals(value)) {
                return format;
            }
        }
        throw new IllegalArgumentException("Unknown format: " + value);
    }
}
