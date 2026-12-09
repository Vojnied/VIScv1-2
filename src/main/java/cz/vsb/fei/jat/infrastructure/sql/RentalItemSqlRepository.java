package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.RentalItemRepository;

public class RentalItemSqlRepository implements RentalItemRepository {

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public RentalItemSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public RentalItem insert(int rentalId, RentalItem item) {
        int itemId = jdbc.insertReturningKey(
                "INSERT INTO dbo.RentalItem "
                        + "(rental_id, copy_id, due_date, return_date, price) "
                        + "VALUES (?, ?, ?, ?, ?)",
                new Object[]{rentalId, item.copy().id(), item.dueDate(),
                        item.returnDate(), item.price()});
        return identityMap.register(RentalItem.class, itemId, item.withId(itemId));
    }
}
