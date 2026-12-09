package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RentalRepository {

    Optional<Rental> findById(int id);

    List<Rental> findAll();

    //Inserts only the rental header; items go through RentalItemRepository
    Rental insert(Rental rental);

    List<Rental> findByCustomer(int customerId);

    List<Rental> findActive();

    List<Rental> findActiveByCustomer(int customerId);

    void markItemReturned(int rentalItemId, LocalDate returnDate);

    void updateStatus(int rentalId, RentalStatus status);

    //Deletes items of the rental that were not returned yet
    void deleteOpenItems(int rentalId);
}
