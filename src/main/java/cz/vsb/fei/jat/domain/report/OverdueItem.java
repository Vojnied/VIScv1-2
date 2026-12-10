package cz.vsb.fei.jat.domain.report;

import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;

public record OverdueItem(Rental rental, RentalItem item, long daysOverdue) {
}
