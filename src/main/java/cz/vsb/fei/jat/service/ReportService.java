package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.domain.report.CountRow;
import cz.vsb.fei.jat.domain.report.Dashboard;
import cz.vsb.fei.jat.domain.report.OverdueItem;
import cz.vsb.fei.jat.domain.report.Report;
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

//Dashboard and period reports for administrators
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
            long customerCount = unit.customers().findAll().size();

            List<Rental> rentalsThisMonth = rentals.stream()
                    .filter(rental -> YearMonth.from(rental.rentalDate()).equals(thisMonth))
                    .filter(rental -> !rental.items().isEmpty())
                    .toList();
            List<Rental> activeRentals = rentals.stream()
                    .filter(rental -> rental.status() == RentalStatus.ACTIVE).toList();
            long itemsOut = activeRentals.stream().flatMap(rental -> rental.items().stream())
                    .filter(item -> !item.isReturned()).count();
            long copiesInService = copies.stream()
                    .filter(copy -> copy.condition() != CopyCondition.RETIRED).count();
            long copiesAvailable = copies.stream()
                    .filter(copy -> unit.copies().isAvailable(copy.id())).count();

            Map<String, CountRow> revenueByMonth = new LinkedHashMap<>();
            for (int monthsAgo = MONTHS_IN_CHART - 1; monthsAgo >= 0; monthsAgo--) {
                String month = thisMonth.minusMonths(monthsAgo).toString();
                revenueByMonth.put(month, new CountRow(month, 0, BigDecimal.ZERO));
            }
            for (Rental rental : rentals) {
                String month = YearMonth.from(rental.rentalDate()).toString();
                if (revenueByMonth.containsKey(month)) {
                    for (RentalItem item : rental.items()) {
                        revenueByMonth.merge(month, new CountRow(month, 1, item.price()),
                                ReportService::combine);
                    }
                }
            }

            List<OverdueItem> overdue = new ArrayList<>();
            for (Rental rental : activeRentals) {
                for (RentalItem item : rental.items()) {
                    if (item.isOverdue(today)) {
                        overdue.add(new OverdueItem(rental, item,
                                ChronoUnit.DAYS.between(item.dueDate(), today)));
                    }
                }
            }
            overdue.sort(Comparator.comparingLong(OverdueItem::daysOverdue).reversed());

            Dashboard dashboard = new Dashboard(
                    totalRevenue(rentalsThisMonth),
                    rentalsThisMonth.size(),
                    activeRentals.size(),
                    itemsOut,
                    customerCount,
                    copiesAvailable,
                    copiesInService,
                    new ArrayList<>(revenueByMonth.values()),
                    groupItemsBy(rentals, (rental, item) -> item.copy().movie().title()).stream()
                            .limit(TOP_MOVIES).toList(),
                    groupItemsBy(rentals, (rental, item) -> item.copy().format().dbValue()),
                    groupItemsBy(rentals, (rental, item) -> rental.branch().name()),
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
                    .filter(rental -> !rental.rentalDate().isBefore(from)
                            && !rental.rentalDate().isAfter(to))
                    .filter(rental -> !rental.items().isEmpty())
                    .toList();
            Report report = new Report(
                    from, to,
                    rentals.size(),
                    rentals.stream().mapToLong(rental -> rental.items().size()).sum(),
                    totalRevenue(rentals),
                    groupItemsBy(rentals, (rental, item) -> item.copy().movie().title()),
                    groupItemsBy(rentals, (rental, item) -> rental.customer().firstName() + " "
                            + rental.customer().lastName() + " (#" + rental.customer().id() + ")"),
                    groupItemsBy(rentals, (rental, item) -> rental.employee().firstName() + " "
                            + rental.employee().lastName() + " (" + rental.employee().branch().name() + ")"),
                    groupItemsBy(rentals, (rental, item) -> rental.branch().name()));
            unit.commit();
            return report;
        }
    }

    //Report as CSV text for the export
    public static String toCsv(Report report) {
        StringBuilder csv = new StringBuilder();
        csv.append("Report;").append(report.from()).append(';').append(report.to()).append('\n');
        csv.append("Rentals;").append(report.rentals()).append('\n');
        csv.append("Items;").append(report.items()).append('\n');
        csv.append("Revenue;").append(report.revenue().toPlainString()).append('\n');
        appendSection(csv, "Movie", report.movies());
        appendSection(csv, "Customer", report.customers());
        appendSection(csv, "Employee", report.employees());
        appendSection(csv, "Branch", report.branches());
        return csv.toString();
    }

    private static void appendSection(StringBuilder csv, String title, List<CountRow> rows) {
        csv.append('\n').append(title).append(";Items;Revenue\n");
        for (CountRow row : rows) {
            csv.append(csvValue(row.label())).append(';').append(row.count()).append(';')
                    .append(row.amount().toPlainString()).append('\n');
        }
    }

    private static String csvValue(String value) {
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private interface ItemLabel {
        String of(Rental rental, RentalItem item);
    }

    private static List<CountRow> groupItemsBy(List<Rental> rentals, ItemLabel itemLabel) {
        Map<String, CountRow> rows = new LinkedHashMap<>();
        for (Rental rental : rentals) {
            for (RentalItem item : rental.items()) {
                String label = itemLabel.of(rental, item);
                rows.merge(label, new CountRow(label, 1, item.price()), ReportService::combine);
            }
        }
        List<CountRow> sorted = new ArrayList<>(rows.values());
        sorted.sort(Comparator.comparingLong(CountRow::count).reversed()
                .thenComparing(CountRow::amount, Comparator.reverseOrder())
                .thenComparing(CountRow::label));
        return sorted;
    }

    private static CountRow combine(CountRow first, CountRow second) {
        return new CountRow(first.label(), first.count() + second.count(),
                first.amount().add(second.amount()));
    }

    private static BigDecimal totalRevenue(List<Rental> rentals) {
        return rentals.stream().map(Rental::totalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
