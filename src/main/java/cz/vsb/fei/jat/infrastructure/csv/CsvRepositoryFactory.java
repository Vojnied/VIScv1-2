package cz.vsb.fei.jat.infrastructure.csv;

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

public class CsvRepositoryFactory implements RepositoryFactory {

    private final CustomerRepository customers;
    private final MovieRepository movies;
    private final ActorRepository actors;
    private final GenreRepository genres;
    private final MovieCopyRepository copies;
    private final RentalBranchRepository branches;
    private final EmployeeRepository employees;
    private final RentalRepository rentals;
    private final TransactionManager transactions;

    public CsvRepositoryFactory(AppConfig config) {
        CsvLoader loader = new CsvLoader(config.csvDir());
        this.customers = new CustomerCsvRepository(loader);
        this.branches = new BranchCsvRepository(loader);
        this.actors = new ActorCsvRepository(loader);
        this.genres = new GenreCsvRepository(loader);
        this.employees = new EmployeeCsvRepository(loader, branches);
        this.movies = new MovieCsvRepository(loader, actors, genres);
        this.copies = new MovieCopyCsvRepository(loader, movies, branches);
        this.rentals = new RentalCsvRepository(
                loader, customers, employees, branches, copies);
        this.transactions = new NoOpTransactionManager();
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
        // nothing to release for file storage
    }
}
