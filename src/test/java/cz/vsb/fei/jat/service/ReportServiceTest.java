package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.exception.AccessDeniedException;
import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.domain.report.CountRow;
import cz.vsb.fei.jat.domain.report.Dashboard;
import cz.vsb.fei.jat.domain.report.Report;
import cz.vsb.fei.jat.support.CsvFixture;
import cz.vsb.fei.jat.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-10-01T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private ReportService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new ReportService(CsvFixture.create(tempDir), CLOCK);
    }

    @Test
    void dashboardSummarisesTheSeedData() {
        Dashboard dashboard = service.dashboard(TestUsers.ADMIN);

        assertEquals(BigDecimal.ZERO, dashboard.revenueThisMonth());
        assertEquals(0, dashboard.rentalsThisMonth());
        assertEquals(1, dashboard.activeRentals());
        assertEquals(1, dashboard.itemsOut());
        assertEquals(4, dashboard.customers());
        assertEquals(6, dashboard.copiesAvailable());
        assertEquals(8, dashboard.copiesInService());

        assertEquals(List.of("2026-05", "2026-06", "2026-07", "2026-08", "2026-09", "2026-10"),
                dashboard.revenueByMonth().stream().map(CountRow::label).toList());
        assertEquals(new BigDecimal("9.00"), dashboard.revenueByMonth().get(3).amount());
        assertEquals(new BigDecimal("3.50"), dashboard.revenueByMonth().get(4).amount());

        assertEquals(List.of("Inception", "The Grand Budapest Hotel", "The Matrix"),
                dashboard.topMovies().stream().map(CountRow::label).toList());
        assertEquals(1, dashboard.overdue().size());
        assertEquals(23, dashboard.overdue().get(0).daysOverdue());
        assertEquals("The Matrix", dashboard.overdue().get(0).item().copy().movie().title());
    }

    @Test
    void reportGroupsAPeriod() {
        Report report = service.report(TestUsers.ADMIN,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 9, 30));

        assertEquals(2, report.rentals());
        assertEquals(3, report.items());
        assertEquals(new BigDecimal("12.50"), report.revenue());
        assertEquals("Eva Kralova (#2)", report.customers().get(0).label());
        assertEquals(2, report.customers().get(0).count());
        assertEquals("Eva Kralova (Ostrava)", report.employees().get(0).label());
        assertEquals(1, report.branches().size());

        Report august = service.report(TestUsers.ADMIN,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31));
        assertEquals(1, august.rentals());

        String csv = ReportService.toCsv(report);
        assertTrue(csv.contains("Revenue;12.50"));
        assertTrue(csv.contains("The Matrix;1;3.50"));
    }

    @Test
    void reportsAreForAdministratorsAndNeedAValidPeriod() {
        assertThrows(AccessDeniedException.class, () -> service.dashboard(TestUsers.user(1)));
        assertThrows(AccessDeniedException.class, () -> service.report(TestUsers.user(1),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        assertThrows(BusinessRuleException.class, () -> service.report(TestUsers.ADMIN,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 8, 1)));
    }
}
