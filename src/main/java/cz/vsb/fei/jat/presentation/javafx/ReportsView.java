package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.CountRow;
import cz.vsb.fei.jat.domain.Report;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.ReportService;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/**
 * Administrator reports for a chosen period: totals and rented items grouped
 * by movie, customer, employee and branch, with an export to a CSV file.
 */
class ReportsView implements View {

    private final ReportService reports;
    private final User actor;
    private final VBox pane = new VBox();
    private final DatePicker from = new DatePicker();
    private final DatePicker to = new DatePicker();
    private final Label statRentals = Ui.label("0", "stat-value");
    private final Label statItems = Ui.label("0", "stat-value");
    private final Label statRevenue = Ui.label("0.00", "stat-value");
    private final Label statAverage = Ui.label("0.00", "stat-value");
    private final TableView<CountRow> movies = table("Movie");
    private final TableView<CountRow> customers = table("Customer");
    private final TableView<CountRow> employees = table("Employee");
    private final TableView<CountRow> branches = table("Branch");
    private Report report;
    private boolean updating;

    ReportsView(ReportService reports, User actor) {
        this.reports = reports;
        this.actor = actor;

        Button export = new Button("Export CSV", Ui.icon(Ui.Icons.DOWNLOAD, 16));
        export.getStyleClass().add("primary");
        export.setOnAction(e -> export());
        HBox header = Ui.header("Reports",
                "Rented items and revenue of a period by movie, customer, employee and branch.",
                export);

        LocalDate today = LocalDate.now();
        from.setValue(today.withDayOfMonth(1));
        to.setValue(today);
        from.setPrefWidth(140);
        to.setPrefWidth(140);
        from.valueProperty().addListener((obs, old, value) -> reload());
        to.valueProperty().addListener((obs, old, value) -> reload());
        HBox period = new HBox(8,
                Ui.label("From", "form-label"), from, Ui.label("to", "form-label"), to,
                preset("This month", today.withDayOfMonth(1), today),
                preset("Last month", today.minusMonths(1).withDayOfMonth(1),
                        today.withDayOfMonth(1).minusDays(1)),
                preset("Last 30 days", today.minusDays(29), today),
                preset("This year", today.withDayOfYear(1), today),
                preset("All time", LocalDate.of(2000, 1, 1), today));
        period.setAlignment(Pos.CENTER_LEFT);

        HBox stats = new HBox(12,
                stat(statRentals, "Rentals"),
                stat(statItems, "Rented items"),
                stat(statRevenue, "Revenue"),
                stat(statAverage, "Average per rental"));
        stats.getChildren().get(2).getStyleClass().add("stat-accent");
        stats.getChildren().forEach(t -> HBox.setHgrow(t, Priority.ALWAYS));

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.add(card("Movies", movies), 0, 0);
        grid.add(card("Customers", customers), 1, 0);
        grid.add(card("Employees", employees), 0, 1);
        grid.add(card("Branches", branches), 1, 1);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            grid.getColumnConstraints().add(column);
            RowConstraints row = new RowConstraints();
            row.setVgrow(Priority.ALWAYS);
            grid.getRowConstraints().add(row);
        }
        VBox.setVgrow(grid, Priority.ALWAYS);

        pane.getStyleClass().add("page");
        pane.getChildren().addAll(header, period, stats, grid);
    }

    @Override
    public Node pane() {
        return pane;
    }

    @Override
    public void setOnChange(Runnable listener) {
        // read-only page
    }

    @Override
    public void refresh() {
        report = reports.report(actor, from.getValue(), to.getValue());
        statRentals.setText(String.valueOf(report.rentals()));
        statItems.setText(String.valueOf(report.items()));
        statRevenue.setText(Ui.money(report.revenue()));
        statAverage.setText(report.rentals() == 0 ? "\u2014" : Ui.money(report.revenue()
                .divide(BigDecimal.valueOf(report.rentals()), 2, RoundingMode.HALF_UP)));
        fill(movies, report.movies());
        fill(customers, report.customers());
        fill(employees, report.employees());
        fill(branches, report.branches());
    }

    private void reload() {
        if (!updating && from.getValue() != null && to.getValue() != null) {
            FxError.run(this::refresh);
        }
    }

    private Button preset(String text, LocalDate start, LocalDate end) {
        Button button = new Button(text);
        button.setOnAction(e -> {
            updating = true;
            from.setValue(start);
            to.setValue(end);
            updating = false;
            reload();
        });
        return button;
    }

    private void export() {
        if (report == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report");
        chooser.setInitialFileName("report-" + report.from() + "-" + report.to() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        File file = chooser.showSaveDialog(pane.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            // the byte order mark makes Excel read the file as UTF-8
            Files.writeString(file.toPath(), "\ufeff" + ReportService.toCsv(report),
                    StandardCharsets.UTF_8);
            Ui.toast("Report saved to " + file.getName());
        } catch (IOException e) {
            FxError.show("The report could not be saved: " + e.getMessage());
        }
    }

    private static VBox stat(Label value, String caption) {
        VBox tile = new VBox(2, value, Ui.label(caption, "stat-label"));
        tile.getStyleClass().add("stat");
        return tile;
    }

    private static VBox card(String title, TableView<CountRow> table) {
        VBox card = new VBox(10, Ui.label(title, "card-title"), table);
        card.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        return card;
    }

    private static TableView<CountRow> table(String what) {
        TableView<CountRow> table = new TableView<>();
        table.getColumns().setAll(List.of(
                Columns.text(what, 190, CountRow::label),
                Columns.node("Items", 130, row -> share(row, table)),
                Columns.text("Revenue", 80, row -> Ui.money(row.amount()))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No rentals in this period"));
        table.setMinHeight(150);
        return table;
    }

    /** Count with a small bar scaled to the largest row of the table. */
    private static Node share(CountRow row, TableView<CountRow> table) {
        long max = table.getItems().stream().mapToLong(CountRow::count).max().orElse(1);
        ProgressBar bar = new ProgressBar((double) row.count() / max);
        bar.getStyleClass().add("meter");
        bar.setPrefWidth(70);
        Label count = new Label(String.valueOf(row.count()));
        count.setMinWidth(24);
        HBox box = new HBox(8, count, bar);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static void fill(TableView<CountRow> table, List<CountRow> rows) {
        table.setItems(FXCollections.observableArrayList(rows));
    }
}
