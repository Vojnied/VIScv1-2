package cz.vsb.fei.jat.repository;

public interface UnitOfWork extends AutoCloseable {

    CustomerRepository customers();

    MovieRepository movies();

    ActorRepository actors();

    GenreRepository genres();

    MovieCopyRepository copies();

    RentalBranchRepository branches();

    EmployeeRepository employees();

    RentalRepository rentals();

    RentalItemRepository rentalItems();

    UserRepository users();

    void commit();

    void rollback();

    @Override
    void close();
}
