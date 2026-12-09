package cz.vsb.fei.jat.domain.report;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;

//Rental item that was not returned by its due date
public record OverdueItem(Rental rental, RentalItem item, long daysOverdue) {
}
