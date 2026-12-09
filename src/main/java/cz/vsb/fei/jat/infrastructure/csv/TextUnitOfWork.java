package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.DataAccessException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.ActorRepository;
import cz.vsb.fei.jat.repository.CustomerRepository;
import cz.vsb.fei.jat.repository.EmployeeRepository;
import cz.vsb.fei.jat.repository.GenreRepository;
import cz.vsb.fei.jat.repository.MovieCopyRepository;
import cz.vsb.fei.jat.repository.MovieRepository;
import cz.vsb.fei.jat.repository.RentalBranchRepository;
import cz.vsb.fei.jat.repository.RentalItemRepository;
import cz.vsb.fei.jat.repository.RentalRepository;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UserRepository;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One text (CSV) unit of work: repositories of the unit share one pending
 * buffer. Both inserts (staged rows) and full-table rewrites (replacement
 * rows) are buffered in one ordered operation list; commit() replays the
 * operations against the CSV files, rollback() or close() without a prior
 * commit() throws the buffer away, so nothing is persisted. Reads always see
 * committed data only (the files); the only exception is ID allocation:
 * nextId() counts rows already buffered in this unit, so two inserts of the
 * same table in one unit get different ids. Closing nothing physically
 * (plain files).
 */
public class TextUnitOfWork implements UnitOfWork {

    private sealed interface Op permits Append, Replace {
    }

    private record Append(String table, Map<String, String> row) implements Op {
    }

    private record Replace(String table, List<Map<String, String>> rows) implements Op {
    }

    private final CsvLoader loader;
    private final List<Op> operations = new ArrayList<>();
    private final IdentityMap identityMap = new IdentityMap();
    private final CustomerRepository customers;
    private final MovieRepository movies;
    private final ActorRepository actors;
    private final GenreRepository genres;
    private final MovieCopyRepository copies;
    private final RentalBranchRepository branches;
    private final EmployeeRepository employees;
    private final RentalRepository rentals;
    private final RentalItemRepository rentalItems;
    private final UserRepository users;
    private boolean committed;
    private boolean closed;

    public TextUnitOfWork(Path csvDir) {
        this.loader = new CsvLoader(csvDir);
        this.customers = new CustomerCsvRepository(this, identityMap);
        this.branches = new BranchCsvRepository(this, identityMap);
        this.employees = new EmployeeCsvRepository(this, identityMap);
        this.actors = new ActorCsvRepository(this, identityMap);
        this.genres = new GenreCsvRepository(this, identityMap);
        this.movies = new MovieCsvRepository(this, identityMap);
        this.copies = new MovieCopyCsvRepository(this, identityMap);
        this.rentals = new RentalCsvRepository(this, identityMap);
        this.rentalItems = new RentalItemCsvRepository(this, identityMap);
        this.users = new UserCsvRepository(this, identityMap);
    }

    CsvLoader loader() {
        requireOpen();
        return loader;
    }

    /**
     * Stages one insert; replayed against the CSV file on commit().
     */
    void stage(String table, Map<String, String> row) {
        requireOpen();
        operations.add(new Append(table, row));
    }

    /**
     * Next id of a table, counting rows buffered in this unit as well, so two
     * inserts of the same table in one unit cannot collide.
     */
    int nextId(String table, String idColumn) {
        requireOpen();
        int max = 0;
        for (Map<String, String> row : rowsForWrite(table)) {
            String raw = row.get(idColumn);
            if (raw != null && !raw.isBlank()) {
                try {
                    max = Math.max(max, Integer.parseInt(raw.trim()));
                } catch (NumberFormatException e) {
                    throw new DataAccessException("Invalid " + idColumn + " in table "
                            + table + ": " + raw, e);
                }
            }
        }
        return max + 1;
    }

    /**
     * Committed rows plus the rows buffered in this unit (copies), for update
     * and id-allocation paths. Pure reads use loader().rows(table) instead and
     * see committed data only.
     */
    List<Map<String, String>> rowsForWrite(String table) {
        requireOpen();
        List<Map<String, String>> rows = loader.rows(table);
        for (Op op : operations) {
            if (op instanceof Append append && append.table().equals(table)) {
                rows.add(new java.util.LinkedHashMap<>(append.row()));
            } else if (op instanceof Replace replace && replace.table().equals(table)) {
                rows = new ArrayList<>();
                for (Map<String, String> row : replace.rows()) {
                    rows.add(new java.util.LinkedHashMap<>(row));
                }
            }
        }
        return rows;
    }

    /**
     * Stages a full-table rewrite (update/delete path), replacing any earlier
     * buffered operations of that table (their rows already take part in the
     * new state, because writers must build it from rowsForWrite).
     */
    void replace(String table, List<Map<String, String>> rows) {
        requireOpen();
        List<Map<String, String>> copy = new ArrayList<>();
        for (Map<String, String> row : rows) {
            copy.add(new java.util.LinkedHashMap<>(row));
        }
        operations.removeIf(op -> op instanceof Append append
                && append.table().equals(table)
                || op instanceof Replace old && old.table().equals(table));
        operations.add(new Replace(table, copy));
    }

    @Override
    public CustomerRepository customers() {
        requireOpen();
        return customers;
    }

    @Override
    public MovieRepository movies() {
        requireOpen();
        return movies;
    }

    @Override
    public ActorRepository actors() {
        requireOpen();
        return actors;
    }

    @Override
    public GenreRepository genres() {
        requireOpen();
        return genres;
    }

    @Override
    public MovieCopyRepository copies() {
        requireOpen();
        return copies;
    }

    @Override
    public RentalBranchRepository branches() {
        requireOpen();
        return branches;
    }

    @Override
    public EmployeeRepository employees() {
        requireOpen();
        return employees;
    }

    @Override
    public RentalRepository rentals() {
        requireOpen();
        return rentals;
    }

    @Override
    public RentalItemRepository rentalItems() {
        requireOpen();
        return rentalItems;
    }

    @Override
    public UserRepository users() {
        requireOpen();
        return users;
    }

    @Override
    public void commit() {
        requireOpen();
        for (Op op : List.copyOf(operations)) {
            String table = op instanceof Append append
                    ? append.table()
                    : ((Replace) op).table();
            CsvTable csvTable = loader.table(table);
            if (op instanceof Append append) {
                csvTable.append(append.row());
            } else if (op instanceof Replace replace) {
                csvTable.writeAll(replace.rows());
            }
        }
        operations.clear();
        committed = true;
    }

    @Override
    public void rollback() {
        requireOpen();
        operations.clear();
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        operations.clear();
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("The unit of work is closed");
        }
    }
}
