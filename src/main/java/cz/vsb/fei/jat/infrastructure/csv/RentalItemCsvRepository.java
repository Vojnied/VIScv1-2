package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.RentalItemRepository;

import java.util.LinkedHashMap;
import java.util.Map;

public class RentalItemCsvRepository implements RentalItemRepository {

    private static final String TABLE = "RentalItem";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public RentalItemCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    /**
     * Inserts exactly one rental item row and returns it with its id. The
     * parent rental aggregate is not touched; a later read rebuilds it.
     */
    @Override
    public RentalItem insert(int rentalId, RentalItem item) {
        int itemId = unit.nextId(TABLE, "rental_item_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("rental_item_id", String.valueOf(itemId));
        row.put("rental_id", String.valueOf(rentalId));
        row.put("copy_id", String.valueOf(item.copy().id()));
        row.put("due_date", item.dueDate().toString());
        row.put("return_date",
                item.returnDate() == null ? "" : item.returnDate().toString());
        row.put("price", item.price().toPlainString());
        unit.stage(TABLE, row);
        return identityMap.register(RentalItem.class, itemId, item.withId(itemId));
    }
}
