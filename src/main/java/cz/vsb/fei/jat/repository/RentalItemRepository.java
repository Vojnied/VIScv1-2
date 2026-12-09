package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.RentalItem;

/**
 * Inserts exactly one rental item row.
 */
public interface RentalItemRepository {

    RentalItem insert(int rentalId, RentalItem item);
}
