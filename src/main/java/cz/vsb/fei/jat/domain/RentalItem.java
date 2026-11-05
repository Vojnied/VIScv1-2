package cz.vsb.fei.jat.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RentalItem(
        int id,
        MovieCopy copy,
        LocalDate dueDate,
        LocalDate returnDate,
        BigDecimal price) {

    public RentalItem withId(int id) {
        return new RentalItem(id, copy, dueDate, returnDate, price);
    }

    public RentalItem withReturnDate(LocalDate returnDate) {
        return new RentalItem(id, copy, dueDate, returnDate, price);
    }

    public boolean isReturned() {
        return returnDate != null;
    }

    public boolean isOverdue(LocalDate today) {
        return returnDate == null && today.isAfter(dueDate);
    }
}
