package cz.vsb.fei.jat.repository;

/**
 * The single persistence entry point known to the rest of the application.
 * A concrete factory (SQL or CSV) is chosen once in App.
 */
public interface RepositoryFactory extends AutoCloseable {

    CustomerRepository customers();

    MovieRepository movies();

    ActorRepository actors();

    GenreRepository genres();

    MovieCopyRepository copies();

    RentalBranchRepository branches();

    EmployeeRepository employees();

    RentalRepository rentals();

    TransactionManager transactions();

    @Override
    void close();
}
