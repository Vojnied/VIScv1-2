package cz.vsb.fei.jat.repository;

//One transaction shared by all repositories it returns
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

    //Ends the unit; without commit() the changes are rolled back
    @Override
    void close();
}
