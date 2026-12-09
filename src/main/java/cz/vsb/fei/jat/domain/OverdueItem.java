package cz.vsb.fei.jat.domain;

/**
 * An item that was not returned by its due date, with its rental (customer,
 * branch) and the number of days it is late.
 */
public record OverdueItem(Rental rental, RentalItem item, long daysOverdue) {
}
