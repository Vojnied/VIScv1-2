package cz.vsb.fei.jat.repository;

/**
 * One unit of work = one transaction = one shared connection/context for ALL
 * repositories obtained from it. Repositories of one unit see each other's
 * uncommitted writes (SQL: same connection; text: same pending buffer).
 *
 * Within one unit every repository returns the same canonical instance for an
 * entity id (identity map): repeated reads never create duplicate objects and
 * parents reached through different queries are the same instance. The map is
 * unit-scoped and discarded with the unit.
 *
 * Commit ends the transaction successfully; close() without a prior commit()
 * rolls back; after close() the unit is unusable.
 */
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

    /** No checked exception; closing without commit rolls back. */
    @Override
    void close();
}
