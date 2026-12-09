package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RentalRepository {

    Optional<Rental> findById(int id);

    List<Rental> findAll();

    /**
     * Inserts the rental together with all of its items. The operation must be
     * atomic: either the rental and every item are stored, or nothing is.
     */
    /**
     * Inserts exactly one rental header row; the items in the record are
     * ignored and have to be inserted one by one through RentalItemRepository.
     */
    Rental insert(Rental rental);

    List<Rental> findByCustomer(int customerId);

    List<Rental> findActive();

    List<Rental> findActiveByCustomer(int customerId);

    void markItemReturned(int rentalItemId, LocalDate returnDate);

    /**
     * Persistence primitive used by the service when the last open item of a
     * rental is returned. Not exposed as a user-facing action.
     */
    void updateStatus(int rentalId, RentalStatus status);

    /**
     * Deletes the not-yet-returned item rows of a rental. Used when a rental is
     * cancelled so the copies become rentable again (the unique open-copy index
     * only covers rows where return_date IS NULL).
     */
    void deleteOpenItems(int rentalId);
}
