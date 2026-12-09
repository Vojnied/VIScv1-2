package cz.vsb.fei.jat.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Rentals of a period (rental date between {@code from} and {@code to},
 * inclusive) grouped by movie, customer, employee and branch. Each list is
 * sorted by the number of items, most first.
 */
public record Report(
        LocalDate from,
        LocalDate to,
        long rentals,
        long items,
        BigDecimal revenue,
        List<CountRow> movies,
        List<CountRow> customers,
        List<CountRow> employees,
        List<CountRow> branches) {

    public Report {
        movies = List.copyOf(movies);
        customers = List.copyOf(customers);
        employees = List.copyOf(employees);
        branches = List.copyOf(branches);
    }
}
