package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.repository.ActorRepository;
import cz.vsb.fei.jat.repository.CustomerRepository;
import cz.vsb.fei.jat.repository.EmployeeRepository;
import cz.vsb.fei.jat.repository.GenreRepository;
import cz.vsb.fei.jat.repository.MovieCopyRepository;
import cz.vsb.fei.jat.repository.MovieRepository;
import cz.vsb.fei.jat.repository.RentalBranchRepository;
import cz.vsb.fei.jat.repository.RentalRepository;
import cz.vsb.fei.jat.repository.RepositoryFactory;
import cz.vsb.fei.jat.repository.TransactionManager;

public class SqlRepositoryFactory implements RepositoryFactory {

    private final CustomerRepository customers;
    private final MovieRepository movies;
    private final ActorRepository actors;
    private final GenreRepository genres;
    private final MovieCopyRepository copies;
    private final RentalBranchRepository branches;
    private final EmployeeRepository employees;
    private final RentalRepository rentals;
    private final TransactionManager transactions;

    public SqlRepositoryFactory(AppConfig config) {
        SqlConnectionProvider provider = new SqlConnectionProvider(config);
        Jdbc jdbc = new Jdbc(provider);
        this.transactions = new SqlTransactionManager(provider);
        this.customers = new CustomerSqlRepository(jdbc);
        this.branches = new BranchSqlRepository(jdbc);
        this.actors = new ActorSqlRepository(jdbc);
        this.genres = new GenreSqlRepository(jdbc);
        this.employees = new EmployeeSqlRepository(jdbc);
        this.movies = new MovieSqlRepository(jdbc, transactions);
        this.copies = new MovieCopySqlRepository(jdbc);
        this.rentals = new RentalSqlRepository(jdbc, transactions);
    }

    @Override
    public CustomerRepository customers() {
        return customers;
    }

    @Override
    public MovieRepository movies() {
        return movies;
    }

    @Override
    public ActorRepository actors() {
        return actors;
    }

    @Override
    public GenreRepository genres() {
        return genres;
    }

    @Override
    public MovieCopyRepository copies() {
        return copies;
    }

    @Override
    public RentalBranchRepository branches() {
        return branches;
    }

    @Override
    public EmployeeRepository employees() {
        return employees;
    }

    @Override
    public RentalRepository rentals() {
        return rentals;
    }

    @Override
    public TransactionManager transactions() {
        return transactions;
    }

    @Override
    public void close() {
        // connections are opened per operation and closed by Jdbc
    }
}
