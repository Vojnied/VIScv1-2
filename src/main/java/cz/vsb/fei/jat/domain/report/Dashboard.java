package cz.vsb.fei.jat.domain.report;

import java.math.BigDecimal;
import java.util.List;

//Numbers and lists shown on the administrator dashboard
public record Dashboard(
        BigDecimal revenueThisMonth,
        long rentalsThisMonth,
        long activeRentals,
        long itemsOut,
        long customers,
        long copiesAvailable,
        long copiesInService,
        List<CountRow> revenueByMonth,
        List<CountRow> topMovies,
        List<CountRow> itemsByFormat,
        List<CountRow> itemsByBranch,
        List<OverdueItem> overdue) {

    public Dashboard {
        revenueByMonth = List.copyOf(revenueByMonth);
        topMovies = List.copyOf(topMovies);
        itemsByFormat = List.copyOf(itemsByFormat);
        itemsByBranch = List.copyOf(itemsByBranch);
        overdue = List.copyOf(overdue);
    }
}
