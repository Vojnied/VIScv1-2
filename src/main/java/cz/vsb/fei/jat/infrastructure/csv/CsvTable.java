package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.DataAccessException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One CSV file with a header row, ';' separated. Values containing the
 * separator, quotes or line breaks are quoted; a doubled quote escapes a quote.
 */
public final class CsvTable {

    private static final char SEPARATOR = ';';

    private final Path file;
    private List<String> header;

    public CsvTable(Path file) {
        this.file = file;
    }

    public List<String> header() {
        if (header == null) {
            List<List<String>> records = parse(readText());
            if (records.isEmpty()) {
                throw new DataAccessException("CSV file has no header: " + file);
            }
            header = new ArrayList<>(records.get(0));
        }
        return header;
    }

    public List<Map<String, String>> readAll() {
        List<List<String>> records = parse(readText());
        if (records.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> columns = records.get(0);
        header = new ArrayList<>(columns);
        List<Map<String, String>> rows = new ArrayList<>();
        for (int r = 1; r < records.size(); r++) {
            List<String> values = records.get(r);
            if (values.size() == 1 && values.get(0).isEmpty()) {
                continue;
            }
            Map<String, String> row = new LinkedHashMap<>();
            for (int c = 0; c < columns.size(); c++) {
                row.put(columns.get(c), c < values.size() ? values.get(c) : "");
            }
            rows.add(row);
        }
        return rows;
    }

    public void append(Map<String, String> row) {
        StringBuilder content = new StringBuilder();
        if (!Files.exists(file)) {
            this.header = new ArrayList<>(row.keySet());
            content.append(headerLine(this.header)).append('\n');
        } else {
            String existing = readText();
            if (!existing.isEmpty() && !existing.endsWith("\n")) {
                content.append('\n');
            }
        }
        content.append(serializeLine(header(), row)).append('\n');
        appendText(content.toString());
    }

    public void writeAll(List<Map<String, String>> rows) {
        List<String> columns = rows.isEmpty() ? header() : new ArrayList<>(rows.get(0).keySet());
        StringBuilder content = new StringBuilder();
        content.append(headerLine(columns)).append('\n');
        for (Map<String, String> row : rows) {
            content.append(serializeLine(columns, row)).append('\n');
        }
        this.header = columns;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, content.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new DataAccessException("Cannot write CSV file: " + file, e);
        }
    }

    public int nextId(String idColumn) {
        int max = 0;
        for (Map<String, String> row : readAll()) {
            String raw = row.get(idColumn);
            if (raw != null && !raw.isBlank()) {
                try {
                    max = Math.max(max, Integer.parseInt(raw.trim()));
                } catch (NumberFormatException e) {
                    throw new DataAccessException(
                            "Invalid id in " + file + ", column " + idColumn + ": " + raw, e);
                }
            }
        }
        return max + 1;
    }

    private String readText() {
        if (!Files.exists(file)) {
            throw new DataAccessException("CSV file not found: " + file);
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Cannot read CSV file: " + file, e);
        }
    }

    private void appendText(String text) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new DataAccessException("Cannot append to CSV file: " + file, e);
        }
    }

    private static String headerLine(List<String> columns) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                line.append(SEPARATOR);
            }
            line.append(escape(columns.get(i)));
        }
        return line.toString();
    }

    private static String serializeLine(List<String> columns, Map<String, String> row) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                line.append(SEPARATOR);
            }
            line.append(escape(row.get(columns.get(i))));
        }
        return line.toString();
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.indexOf(SEPARATOR) >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    private static List<List<String>> parse(String text) {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == SEPARATOR) {
                record.add(field.toString());
                field.setLength(0);
            } else if (c == '\n') {
                record.add(field.toString());
                field.setLength(0);
                records.add(record);
                record = new ArrayList<>();
            } else if (c != '\r') {
                field.append(c);
            }
        }
        if (field.length() > 0 || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }
}
