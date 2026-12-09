package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.exception.DataAccessException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

//Opens the CSV tables and converts column values
public final class CsvLoader {

    private final Path directory;

    public CsvLoader(Path directory) {
        this.directory = directory;
    }

    public Path directory() {
        return directory;
    }

    public CsvTable table(String tableName) {
        return new CsvTable(directory.resolve(tableName + ".csv"));
    }

    public List<Map<String, String>> rows(String tableName) {
        return table(tableName).readAll();
    }

    public static String text(Map<String, String> row, String column) {
        String value = row.get(column);
        return value == null || value.isEmpty() ? null : value;
    }

    public static String required(Map<String, String> row, String column) {
        String value = text(row, column);
        if (value == null) {
            throw new DataAccessException("Missing value in CSV column '" + column + "'");
        }
        return value;
    }

    public static int integer(Map<String, String> row, String column) {
        try {
            return Integer.parseInt(required(row, column).trim());
        } catch (NumberFormatException e) {
            throw new DataAccessException("Invalid number in CSV column '" + column + "'", e);
        }
    }

    public static Integer optionalInteger(Map<String, String> row, String column) {
        String value = text(row, column);
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new DataAccessException("Invalid number in CSV column '" + column + "'", e);
        }
    }

    public static LocalDate date(Map<String, String> row, String column) {
        String value = text(row, column);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new DataAccessException("Invalid date in CSV column '" + column + "'", e);
        }
    }

    public static BigDecimal decimal(Map<String, String> row, String column) {
        try {
            return new BigDecimal(required(row, column).trim());
        } catch (NumberFormatException e) {
            throw new DataAccessException("Invalid decimal in CSV column '" + column + "'", e);
        }
    }
}
