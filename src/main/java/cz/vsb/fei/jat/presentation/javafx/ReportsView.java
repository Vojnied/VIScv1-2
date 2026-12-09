package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.report.CountRow;
import cz.vsb.fei.jat.domain.report.Report;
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

//Reports for a chosen period with CSV export
class ReportsView implements View {

    private final ReportService reportService;
    private final User actor;
    private final VBox pane = new VBox();
    private final DatePicker fromPicker = new DatePicker();
    private final DatePicker toPicker = new DatePicker();
    private final Label statRentals = Ui.label("0", "stat-value");
    private final Label statItems = Ui.label("0", "stat-value");
    private final Label statRevenue = Ui.label("0.00", "stat-value");
    private final Label statAverage = Ui.label("0.00", "stat-value");
    private final TableView<CountRow> moviesTable = reportTable("Movie");
    private final TableView<CountRow> customersTable = reportTable("Customer");
    private final TableView<CountRow> employeesTable = reportTable("Employee");
    private final TableView<CountRow> branchesTable = reportTable("Branch");
    private Report report;
    private boolean changingPeriod;

    ReportsView(ReportService reportService, User actor) {
        this.reportService = reportService;
        this.actor = actor;

        Button export = new Button("Export CSV", Ui.icon(Ui.Icons.DOWNLOAD, 16));
        export.getStyleClass().add("primary");
        export.setOnAction(e -> exportCsv());
        HBox header = Ui.header("Reports",
                "Rented items and revenue of a period by movie, customer, employee and branch.",
                export);

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfMonth(1));
        toPicker.setValue(today);
        fromPicker.setPrefWidth(140);
        toPicker.setPrefWidth(140);
        fromPicker.valueProperty().addListener((obs, old, value) -> reloadReport());
        toPicker.valueProperty().addListener((obs, old, value) -> reloadReport());
        HBox period = new HBox(8,
                Ui.label("From", "form-label"), fromPicker, Ui.label("to", "form-label"), toPicker,
                periodButton("This month", today.withDayOfMonth(1), today),
                periodButton("Last month", today.minusMonths(1).withDayOfMonth(1),
                        today.withDayOfMonth(1).minusDays(1)),
                periodButton("Last 30 days", today.minusDays(29), today),
                periodButton("This year", today.withDayOfYear(1), today),
                periodButton("All time", LocalDate.of(2000, 1, 1), today));
        period.setAlignment(Pos.CENTER_LEFT);

        VBox revenueTile = statTile(statRevenue, "Revenue");
        revenueTile.getStyleClass().add("stat-accent");
        HBox stats = new HBox(12,
                statTile(statRentals, "Rentals"),
                statTile(statItems, "Rented items"),
                revenueTile,
                statTile(statAverage, "Average per rental"));
        stats.getChildren().forEach(tile -> HBox.setHgrow(tile, Priority.ALWAYS));

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.add(card("Movies", moviesTable), 0, 0);
        grid.add(card("Customers", customersTable), 1, 0);
        grid.add(card("Employees", employeesTable), 0, 1);
        grid.add(card("Branches", branchesTable), 1, 1);
        for (int index = 0; index < 2; index++) {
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
    }

    @Override
    public void refresh() {
        report = reportService.report(actor, fromPicker.getValue(), toPicker.getValue());
        statRentals.setText(String.valueOf(report.rentals()));
        statItems.setText(String.valueOf(report.items()));
        statRevenue.setText(Ui.money(report.revenue()));
        statAverage.setText(report.rentals() == 0 ? "\u2014" : Ui.money(report.revenue()
                .divide(BigDecimal.valueOf(report.rentals()), 2, RoundingMode.HALF_UP)));
        fill(moviesTable, report.movies());
        fill(customersTable, report.customers());
        fill(employeesTable, report.employees());
        fill(branchesTable, report.branches());
    }

    private void reloadReport() {
        if (!changingPeriod && fromPicker.getValue() != null && toPicker.getValue() != null) {
            FxError.run(this::refresh);
        }
    }

    private Button periodButton(String text, LocalDate start, LocalDate end) {
        Button button = new Button(text);
        button.setOnAction(e -> {
            changingPeriod = true;
            fromPicker.setValue(start);
            toPicker.setValue(end);
            changingPeriod = false;
            reloadReport();
        });
        return button;
    }

    private void exportCsv() {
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
            Files.writeString(file.toPath(), "\ufeff" + ReportService.toCsv(report),
                    StandardCharsets.UTF_8);
            Ui.toast("Report saved to " + file.getName());
        } catch (IOException e) {
            FxError.showWarning("The report could not be saved: " + e.getMessage());
        }
    }

    private static VBox statTile(Label value, String caption) {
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

    private static TableView<CountRow> reportTable(String labelHeader) {
        TableView<CountRow> table = new TableView<>();
        table.getColumns().setAll(List.of(
                Columns.text(labelHeader, 190, CountRow::label),
                Columns.node("Items", 130, row -> countWithBar(row, table)),
                Columns.text("Revenue", 80, row -> Ui.money(row.amount()))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No rentals in this period"));
        table.setMinHeight(150);
        return table;
    }

    private static Node countWithBar(CountRow row, TableView<CountRow> table) {
        long maxCount = table.getItems().stream().mapToLong(CountRow::count).max().orElse(1);
        ProgressBar bar = new ProgressBar((double) row.count() / maxCount);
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
