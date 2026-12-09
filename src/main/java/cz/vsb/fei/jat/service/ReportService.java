package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.CountRow;
import cz.vsb.fei.jat.domain.Dashboard;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.OverdueItem;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.domain.Report;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only statistics for administrators, computed from the rentals the
 * repositories already return (no extra tables or queries).
 * <p>
 * Counting rule: a rental item row is a billed item (its price is revenue).
 * Cancelling deletes the items that were not returned, so a cancelled rental
 * contributes only the items the customer really had; a rental counts when
 * it has at least one billed item.
 */
public class ReportService {

    private static final int MONTHS_IN_CHART = 6;
    private static final int TOP_MOVIES = 5;

    private final UnitOfWorkFactory factory;
    private final Clock clock;

    public ReportService(UnitOfWorkFactory factory) {
        this(factory, Clock.systemDefaultZone());
    }

    public ReportService(UnitOfWorkFactory factory, Clock clock) {
        this.factory = factory;
        this.clock = clock;
    }

    public Dashboard dashboard(User actor) {
        Authorization.requireAdmin(actor, "see the dashboard");
        LocalDate today = LocalDate.now(clock);
        YearMonth thisMonth = YearMonth.from(today);
        try (UnitOfWork unit = factory.createUnit()) {
            List<Rental> rentals = unit.rentals().findAll();
            List<MovieCopy> copies = unit.copies().findAll();
            long customers = unit.customers().findAll().size();

            List<Rental> monthRentals = rentals.stream()
                    .filter(r -> YearMonth.from(r.rentalDate()).equals(thisMonth))
                    .filter(r -> !r.items().isEmpty())
                    .toList();
            List<Rental> active = rentals.stream()
                    .filter(r -> r.status() == RentalStatus.ACTIVE).toList();
            long itemsOut = active.stream().flatMap(r -> r.items().stream())
                    .filter(i -> !i.isReturned()).count();
            long inService = copies.stream()
                    .filter(c -> c.condition() != CopyCondition.RETIRED).count();
            long available = copies.stream()
                    .filter(c -> unit.copies().isAvailable(c.id())).count();

            Map<String, CountRow> byMonth = new LinkedHashMap<>();
            for (int i = MONTHS_IN_CHART - 1; i >= 0; i--) {
                String label = thisMonth.minusMonths(i).toString();
                byMonth.put(label, new CountRow(label, 0, BigDecimal.ZERO));
            }
            for (Rental rental : rentals) {
                String label = YearMonth.from(rental.rentalDate()).toString();
                if (byMonth.containsKey(label)) {
                    for (RentalItem item : rental.items()) {
                        byMonth.merge(label, new CountRow(label, 1, item.price()), ReportService::add);
                    }
                }
            }

            List<OverdueItem> overdue = new ArrayList<>();
            for (Rental rental : active) {
                for (RentalItem item : rental.items()) {
                    if (item.isOverdue(today)) {
                        overdue.add(new OverdueItem(rental, item,
                                ChronoUnit.DAYS.between(item.dueDate(), today)));
                    }
                }
            }
            overdue.sort(Comparator.comparingLong(OverdueItem::daysOverdue).reversed());

            Dashboard dashboard = new Dashboard(
                    sum(monthRentals),
                    monthRentals.size(),
                    active.size(),
                    itemsOut,
                    customers,
                    available,
                    inService,
                    new ArrayList<>(byMonth.values()),
                    group(rentals, (r, i) -> i.copy().movie().title()).stream()
                            .limit(TOP_MOVIES).toList(),
                    group(rentals, (r, i) -> i.copy().format().dbValue()),
                    group(rentals, (r, i) -> r.branch().name()),
                    overdue);
            unit.commit();
            return dashboard;
        }
    }

    public Report report(User actor, LocalDate from, LocalDate to) {
        Authorization.requireAdmin(actor, "see reports");
        if (from == null || to == null) {
            throw new BusinessRuleException("Choose both the start and the end of the period");
        }
        if (from.isAfter(to)) {
            throw new BusinessRuleException("The start of the period must not be after its end");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            List<Rental> rentals = unit.rentals().findAll().stream()
                    .filter(r -> !r.rentalDate().isBefore(from) && !r.rentalDate().isAfter(to))
                    .filter(r -> !r.items().isEmpty())
                    .toList();
            Report report = new Report(
                    from, to,
                    rentals.size(),
                    rentals.stream().mapToLong(r -> r.items().size()).sum(),
                    sum(rentals),
                    group(rentals, (r, i) -> i.copy().movie().title()),
                    group(rentals, (r, i) -> r.customer().firstName() + " "
                            + r.customer().lastName() + " (#" + r.customer().id() + ")"),
                    group(rentals, (r, i) -> r.employee().firstName() + " "
                            + r.employee().lastName() + " (" + r.employee().branch().name() + ")"),
                    group(rentals, (r, i) -> r.branch().name()));
            unit.commit();
            return report;
        }
    }

    /**
     * The report as a semicolon-separated text (opens directly in a Czech
     * Excel); the UI saves it to a file the user chooses.
     */
    public static String toCsv(Report report) {
        StringBuilder csv = new StringBuilder();
        csv.append("Report;").append(report.from()).append(';').append(report.to()).append('\n');
        csv.append("Rentals;").append(report.rentals()).append('\n');
        csv.append("Items;").append(report.items()).append('\n');
        csv.append("Revenue;").append(report.revenue().toPlainString()).append('\n');
        section(csv, "Movie", report.movies());
        section(csv, "Customer", report.customers());
        section(csv, "Employee", report.employees());
        section(csv, "Branch", report.branches());
        return csv.toString();
    }

    private static void section(StringBuilder csv, String title, List<CountRow> rows) {
        csv.append('\n').append(title).append(";Items;Revenue\n");
        for (CountRow row : rows) {
            csv.append(quote(row.label())).append(';').append(row.count()).append(';')
                    .append(row.amount().toPlainString()).append('\n');
        }
    }

    private static String quote(String value) {
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private interface ItemKey {
        String of(Rental rental, RentalItem item);
    }

    private static List<CountRow> group(List<Rental> rentals, ItemKey key) {
        Map<String, CountRow> rows = new LinkedHashMap<>();
        for (Rental rental : rentals) {
            for (RentalItem item : rental.items()) {
                String label = key.of(rental, item);
                rows.merge(label, new CountRow(label, 1, item.price()), ReportService::add);
            }
        }
        List<CountRow> sorted = new ArrayList<>(rows.values());
        sorted.sort(Comparator.comparingLong(CountRow::count).reversed()
                .thenComparing(CountRow::amount, Comparator.reverseOrder())
                .thenComparing(CountRow::label));
        return sorted;
    }

    private static CountRow add(CountRow a, CountRow b) {
        return new CountRow(a.label(), a.count() + b.count(), a.amount().add(b.amount()));
    }

    private static BigDecimal sum(List<Rental> rentals) {
        return rentals.stream().map(Rental::totalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

}
