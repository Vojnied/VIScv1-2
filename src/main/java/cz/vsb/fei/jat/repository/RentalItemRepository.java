package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.RentalItem;

public interface RentalItemRepository {

    RentalItem insert(int rentalId, RentalItem item);
}
