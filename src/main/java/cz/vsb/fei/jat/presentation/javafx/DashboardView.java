package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.report.CountRow;
import cz.vsb.fei.jat.domain.report.Dashboard;
import cz.vsb.fei.jat.domain.report.OverdueItem;
import cz.vsb.fei.jat.service.ReportService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

//Administrator overview with numbers and charts
class DashboardView implements View {

    private final ReportService reportService;
    private final User actor;
    private final VBox content = new VBox(16);
    private final ScrollPane pane = new ScrollPane(content);

    DashboardView(ReportService reportService, User actor) {
        this.reportService = reportService;
        this.actor = actor;
        content.getStyleClass().add("page");
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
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
        Dashboard dashboard = reportService.dashboard(actor);
        LocalDate today = LocalDate.now();

        Button refresh = new Button("Refresh", Ui.icon(Ui.Icons.REFRESH, 16));
        refresh.setOnAction(e -> FxError.run(this::refresh));
        HBox header = Ui.header("Dashboard",
                "Overview of the rental, " + today.format(DateTimeFormatter.ofPattern("d MMMM yyyy",
                        Locale.ENGLISH)) + ".", refresh);

        HBox tiles = new HBox(12,
                tile(Ui.money(dashboard.revenueThisMonth()), "Revenue this month", "stat-accent"),
                tile(String.valueOf(dashboard.rentalsThisMonth()), "Rentals this month", null),
                tile(String.valueOf(dashboard.activeRentals()), "Active rentals ("
                        + dashboard.itemsOut() + (dashboard.itemsOut() == 1 ? " item)" : " items)"), null),
                tile(String.valueOf(dashboard.overdue().size()), "Overdue items",
                        dashboard.overdue().isEmpty() ? null : "stat-danger"),
                tile(String.valueOf(dashboard.customers()), "Customers", null),
                copiesTile(dashboard));
        tiles.getChildren().forEach(tile -> HBox.setHgrow(tile, Priority.ALWAYS));

        GridPane charts = new GridPane();
        charts.setHgap(16);
        charts.setVgap(16);
        charts.add(card("Revenue, last 6 months",
                "Price of the items rented in each month", revenueChart(dashboard.revenueByMonth())), 0, 0);
        charts.add(card("Most rented movies", "Rented items of all time",
                topMoviesChart(dashboard.topMovies())), 1, 0);
        charts.add(card("Overdue items",
                "Not returned by the due date \u2014 call the customer", overdueTable(dashboard)), 0, 1);
        VBox itemsByCategory = new VBox(16,
                meterList("By format", dashboard.itemsByFormat()),
                meterList("By branch", dashboard.itemsByBranch()));
        charts.add(card("Rented items", "All time", itemsByCategory), 1, 1);
        ColumnConstraints wideColumn = new ColumnConstraints();
        wideColumn.setPercentWidth(58);
        ColumnConstraints narrowColumn = new ColumnConstraints();
        narrowColumn.setPercentWidth(42);
        charts.getColumnConstraints().setAll(wideColumn, narrowColumn);

        content.getChildren().setAll(header, tiles, charts);
    }

    private static VBox tile(String value, String caption, String styleClass) {
        Label label = Ui.label(caption, "stat-label");
        label.setWrapText(true);
        VBox tile = new VBox(2, Ui.label(value, "stat-value"), label);
        tile.getStyleClass().add("stat");
        tile.setMinWidth(120);
        if (styleClass != null) {
            tile.getStyleClass().add(styleClass);
        }
        return tile;
    }

    private static VBox copiesTile(Dashboard dashboard) {
        ProgressBar meter = new ProgressBar(dashboard.copiesInService() == 0 ? 0
                : (double) dashboard.copiesAvailable() / dashboard.copiesInService());
        meter.getStyleClass().add("meter");
        meter.setMaxWidth(Double.MAX_VALUE);
        VBox tile = new VBox(4,
                Ui.label(dashboard.copiesAvailable() + " / " + dashboard.copiesInService(), "stat-value"),
                meter,
                Ui.label("Copies available", "stat-label"));
        tile.getStyleClass().add("stat");
        tile.setMinWidth(140);
        return tile;
    }

    private static VBox card(String title, String subtitle, Node body) {
        VBox card = new VBox(4, Ui.label(title, "card-title"), Ui.label(subtitle, "muted"), body);
        card.getStyleClass().add("card");
        VBox.setMargin(body, new Insets(8, 0, 0, 0));
        VBox.setVgrow(body, Priority.ALWAYS);
        return card;
    }

    private static BarChart<String, Number> revenueChart(List<CountRow> months) {
        CategoryAxis monthAxis = new CategoryAxis();
        NumberAxis revenueAxis = new NumberAxis();
        revenueAxis.setForceZeroInRange(true);
        BarChart<String, Number> chart = new BarChart<>(monthAxis, revenueAxis);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (CountRow month : months) {
            String label = YearMonth.parse(month.label()).getMonth()
                    .getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            XYChart.Data<String, Number> data = new XYChart.Data<>(label, month.amount());
            addTooltip(data, month.label() + ": " + Ui.money(month.amount()) + " \u00b7 "
                    + month.count() + (month.count() == 1 ? " item" : " items"));
            series.getData().add(data);
        }
        chart.getData().add(series);
        applyChartStyle(chart);
        chart.setCategoryGap(28);
        return chart;
    }

    private static BarChart<Number, String> topMoviesChart(List<CountRow> movies) {
        NumberAxis countAxis = new NumberAxis();
        long maxCount = movies.stream().mapToLong(CountRow::count).max().orElse(0);
        countAxis.setAutoRanging(false);
        countAxis.setLowerBound(0);
        countAxis.setUpperBound(maxCount + 1);
        countAxis.setTickUnit(Math.max(1, (maxCount + 1) / 5));
        countAxis.setMinorTickVisible(false);
        CategoryAxis movieAxis = new CategoryAxis();
        BarChart<Number, String> chart = new BarChart<>(countAxis, movieAxis);
        chart.getStyleClass().add("hbar-chart");
        XYChart.Series<Number, String> series = new XYChart.Series<>();
        for (int index = movies.size() - 1; index >= 0; index--) {
            CountRow movie = movies.get(index);
            XYChart.Data<Number, String> data = new XYChart.Data<>(movie.count(), movie.label());
            addTooltip(data, movie.label() + ": " + movie.count()
                    + (movie.count() == 1 ? " item" : " items") + " \u00b7 " + Ui.money(movie.amount()));
            series.getData().add(data);
        }
        chart.getData().add(series);
        applyChartStyle(chart);
        chart.setCategoryGap(14);
        return chart;
    }

    private static void applyChartStyle(BarChart<?, ?> chart) {
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setVerticalGridLinesVisible(false);
        chart.setPrefHeight(250);
        chart.setMinHeight(220);
    }

    private static <X, Y> void addTooltip(XYChart.Data<X, Y> data, String text) {
        data.nodeProperty().addListener((obs, old, node) -> {
            if (node != null) {
                Tooltip tooltip = new Tooltip(text);
                tooltip.setShowDelay(Duration.millis(80));
                Tooltip.install(node, tooltip);
            }
        });
    }

    private static VBox meterList(String title, List<CountRow> rows) {
        VBox list = new VBox(8, Ui.section(title));
        long maxCount = rows.stream().mapToLong(CountRow::count).max().orElse(1);
        for (CountRow row : rows) {
            Label name = new Label(row.label());
            name.setMinWidth(90);
            name.setPrefWidth(90);
            ProgressBar bar = new ProgressBar((double) row.count() / maxCount);
            bar.getStyleClass().add("meter");
            bar.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(bar, Priority.ALWAYS);
            Label figure = Ui.label(row.count() + " \u00b7 " + Ui.money(row.amount()), "muted");
            figure.setMinWidth(Label.USE_PREF_SIZE);
            HBox line = new HBox(10, name, bar, figure);
            line.setAlignment(Pos.CENTER_LEFT);
            list.getChildren().add(line);
        }
        if (rows.isEmpty()) {
            list.getChildren().add(Ui.label("No rentals yet", "muted"));
        }
        return list;
    }

    private static TableView<OverdueItem> overdueTable(Dashboard dashboard) {
        TableView<OverdueItem> table = new TableView<>(FXCollections.observableArrayList(dashboard.overdue()));
        table.getColumns().setAll(List.of(
                Columns.text("Customer", 130, overdue -> Ui.fullName(overdue.rental().customer())),
                Columns.text("Phone", 130, overdue -> overdue.rental().customer().phone() == null
                        ? "\u2014" : overdue.rental().customer().phone()),
                Columns.text("Movie", 150, overdue -> overdue.item().copy().movie().title()),
                Columns.node("Late", 90, DashboardView::daysLatePill)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Nothing is overdue \u2014 well done!"));
        table.setPrefHeight(230);
        table.setMinHeight(180);
        return table;
    }

    private static Label daysLatePill(OverdueItem overdue) {
        Label pill = Ui.pill(overdue.daysOverdue()
                + (overdue.daysOverdue() == 1 ? " day" : " days"), "danger");
        Tooltip.install(pill, new Tooltip("Due " + overdue.item().dueDate()));
        return pill;
    }
}
