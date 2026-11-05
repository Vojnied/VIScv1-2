package cz.vsb.fei.jat.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record Rental(
        int id,
        Customer customer,
        Employee employee,
        RentalBranch branch,
        LocalDate rentalDate,
        RentalStatus status,
        List<RentalItem> items) {

    public Rental {
        items = List.copyOf(items);
    }

    public Rental withId(int id) {
        return new Rental(id, customer, employee, branch, rentalDate, status, items);
    }

    public Rental withStatus(RentalStatus status) {
        return new Rental(id, customer, employee, branch, rentalDate, status, items);
    }

    public BigDecimal totalPrice() {
        return items.stream()
                .map(RentalItem::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
