package cz.vsb.fei.jat.domain.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

//Rented items of a period grouped by movie, customer, employee and branch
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
