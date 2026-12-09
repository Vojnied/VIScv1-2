package cz.vsb.fei.jat.domain;

//Rental item that was not returned by its due date
public record OverdueItem(Rental rental, RentalItem item, long daysOverdue) {
}
