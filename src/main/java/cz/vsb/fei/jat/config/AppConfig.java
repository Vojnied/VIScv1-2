package cz.vsb.fei.jat.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads config.properties from the working directory, with -Dkey=value system
 * property overrides. The DB password may also come from the DB_PASSWORD
 * environment variable. No credentials are hardcoded here.
 */
public final class AppConfig {

    public enum Storage {
        SQL,
        CSV,
        /** Alias of CSV, the name used in the task description ("TextConn"). */
        TEXT
    }

    private final Storage storage;
    private final String dbHost;
    private final String dbPort;
    private final String dbName;
    private final String dbUser;
    private final String dbPassword;
    private final Path csvDir;

    private AppConfig(Storage storage, String dbHost, String dbPort, String dbName,
                      String dbUser, String dbPassword, Path csvDir) {
        this.storage = storage;
        this.dbHost = dbHost;
        this.dbPort = dbPort;
        this.dbName = dbName;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.csvDir = csvDir;
    }

    public static AppConfig load() {
        Path file = Path.of("config.properties");
        Properties props = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + file, e);
            }
        }
        return from(props);
    }

    public static AppConfig from(Properties props) {
        String storageValue = value(props, "storage", "csv");
        Storage storage;
        try {
            storage = Storage.valueOf(storageValue.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("storage must be 'sql', 'csv' or 'text', got: " + storageValue);
        }

        String password = System.getenv("DB_PASSWORD");
        if (password == null || password.isBlank()) {
            password = value(props, "db.password", "");
        }

        return new AppConfig(
                storage,
                value(props, "db.host", "localhost"),
                value(props, "db.port", "1433"),
                value(props, "db.name", "MovieRental"),
                value(props, "db.user", "sa"),
                password,
                Path.of(value(props, "csv.dir", "./data/csv")));
    }

    private static String value(Properties props, String key, String fallback) {
        String override = System.getProperty(key);
        if (override != null && !override.isBlank()) {
            return override;
        }
        String fromFile = props.getProperty(key);
        if (fromFile != null && !fromFile.isBlank()) {
            return fromFile;
        }
        return fallback;
    }

    public Storage storage() {
        return storage;
    }

    public String dbHost() {
        return dbHost;
    }

    public String dbPort() {
        return dbPort;
    }

    public String dbName() {
        return dbName;
    }

    public String dbUser() {
        return dbUser;
    }

    public String dbPassword() {
        return dbPassword;
    }

    public Path csvDir() {
        return csvDir;
    }
}
