package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.exception.DataAccessException;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//CSV unit of work: changes are buffered and written to the files on commit()
public class TextUnitOfWork implements UnitOfWork {

    private sealed interface Operation permits Append, Replace {
    }

    private record Append(String table, Map<String, String> row) implements Operation {
    }

    private record Replace(String table, List<Map<String, String>> rows) implements Operation {
    }

    private final CsvLoader loader;
    private final List<Operation> operations = new ArrayList<>();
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

    //Buffers a new row of the table
    void stageAppend(String table, Map<String, String> row) {
        requireOpen();
        operations.add(new Append(table, row));
    }

    //Next free id of the table, including rows buffered in this unit
    int nextId(String table, String idColumn) {
        requireOpen();
        int maxId = 0;
        for (Map<String, String> row : rowsForWrite(table)) {
            String rawId = row.get(idColumn);
            if (rawId != null && !rawId.isBlank()) {
                try {
                    maxId = Math.max(maxId, Integer.parseInt(rawId.trim()));
                } catch (NumberFormatException e) {
                    throw new DataAccessException("Invalid " + idColumn + " in table "
                            + table + ": " + rawId, e);
                }
            }
        }
        return maxId + 1;
    }

    //Rows of the table including the changes buffered in this unit
    List<Map<String, String>> rowsForWrite(String table) {
        requireOpen();
        List<Map<String, String>> rows = loader.rows(table);
        for (Operation operation : operations) {
            if (operation instanceof Append append && append.table().equals(table)) {
                rows.add(new LinkedHashMap<>(append.row()));
            } else if (operation instanceof Replace replace && replace.table().equals(table)) {
                rows = new ArrayList<>();
                for (Map<String, String> row : replace.rows()) {
                    rows.add(new LinkedHashMap<>(row));
                }
            }
        }
        return rows;
    }

    //Buffers new content of the whole table
    void stageReplace(String table, List<Map<String, String>> rows) {
        requireOpen();
        List<Map<String, String>> rowsCopy = new ArrayList<>();
        for (Map<String, String> row : rows) {
            rowsCopy.add(new LinkedHashMap<>(row));
        }
        operations.removeIf(operation -> operation instanceof Append append
                && append.table().equals(table)
                || operation instanceof Replace old && old.table().equals(table));
        operations.add(new Replace(table, rowsCopy));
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
        for (Operation operation : operations) {
            if (operation instanceof Append append) {
                loader.table(append.table()).append(append.row());
            } else if (operation instanceof Replace replace) {
                loader.table(replace.table()).writeAll(replace.rows());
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
