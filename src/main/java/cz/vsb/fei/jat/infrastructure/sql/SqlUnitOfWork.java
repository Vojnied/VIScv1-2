package cz.vsb.fei.jat.infrastructure.sql;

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

import java.sql.Connection;
import java.sql.SQLException;

/**
 * One SQL unit of work: every repository is built on the same JDBC connection
 * (autoCommit=false), so their writes are one atomic transaction. Units are
 * created by SqlUnitOfWorkFactory and must be used inside try-with-resources;
 * close() without commit rolls back and closes the connection.
 */
public class SqlUnitOfWork implements UnitOfWork {

    private final SqlConnector connector;
    private final Jdbc jdbc;
    private final IdentityMap identityMap;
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

    SqlUnitOfWork(SqlConnector connector) {
        this.connector = connector;
        this.jdbc = new Jdbc((Connection) connector.connection());
        this.identityMap = new IdentityMap();
        this.customers = new CustomerSqlRepository(jdbc, identityMap);
        this.branches = new BranchSqlRepository(jdbc, identityMap);
        this.actors = new ActorSqlRepository(jdbc, identityMap);
        this.genres = new GenreSqlRepository(jdbc, identityMap);
        this.employees = new EmployeeSqlRepository(jdbc, identityMap);
        this.movies = new MovieSqlRepository(jdbc, identityMap);
        this.copies = new MovieCopySqlRepository(jdbc, identityMap);
        this.rentals = new RentalSqlRepository(jdbc, identityMap);
        this.rentalItems = new RentalItemSqlRepository(jdbc, identityMap);
        this.users = new UserSqlRepository(jdbc, identityMap);
    }

    /**
     * Number of SELECT statements run in this unit; for tests that prove a
     * cached findById does not query again.
     */
    long queryCount() {
        return jdbc.queryCount();
    }

    Connection connection() {
        requireOpen();
        return connector.connection();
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
        Connection connection = connector.connection();
        try {
            connection.commit();
            committed = true;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot commit the transaction", e);
        }
    }

    @Override
    public void rollback() {
        requireOpen();
        Connection connection = connector.connection();
        try {
            connection.rollback();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot roll back the transaction", e);
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (!committed) {
            try {
                connector.connection().rollback();
            } catch (SQLException ignored) {
                // the close itself is the important part
            }
        }
        connector.close();
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("The unit of work is closed");
        }
    }
}
