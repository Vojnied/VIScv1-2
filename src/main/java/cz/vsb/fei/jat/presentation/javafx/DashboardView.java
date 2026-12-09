package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.CountRow;
import cz.vsb.fei.jat.domain.Dashboard;
import cz.vsb.fei.jat.domain.OverdueItem;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.ReportService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import javafx.collections.FXCollections;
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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Administrator overview: headline tiles, revenue of the last six months,
 * the most rented movies, items per format and branch and the list of
 * overdue items with the customer's phone number.
 */
class DashboardView implements View {

    private final ReportService reports;
    private final User actor;
    private final VBox content = new VBox(16);
    private final ScrollPane pane = new ScrollPane(content);

    DashboardView(ReportService reports, User actor) {
        this.reports = reports;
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
        // read-only page
    }

    @Override
    public void refresh() {
        Dashboard d = reports.dashboard(actor);
        LocalDate today = LocalDate.now();

        Button refresh = new Button("Refresh", Ui.icon(Ui.Icons.REFRESH, 16));
        refresh.setOnAction(e -> FxError.run(this::refresh));
        HBox header = Ui.header("Dashboard",
                "Overview of the rental, " + today.format(DateTimeFormatter.ofPattern("d MMMM yyyy",
                        Locale.ENGLISH)) + ".", refresh);

        HBox tiles = new HBox(12,
                tile(Ui.money(d.revenueThisMonth()), "Revenue this month", "stat-accent"),
                tile(String.valueOf(d.rentalsThisMonth()), "Rentals this month", null),
                tile(String.valueOf(d.activeRentals()), "Active rentals ("
                        + d.itemsOut() + (d.itemsOut() == 1 ? " item)" : " items)"), null),
                tile(String.valueOf(d.overdue().size()), "Overdue items",
                        d.overdue().isEmpty() ? null : "stat-danger"),
                tile(String.valueOf(d.customers()), "Customers", null),
                copiesTile(d));
        tiles.getChildren().forEach(t -> HBox.setHgrow(t, Priority.ALWAYS));

        GridPane charts = new GridPane();
        charts.setHgap(16);
        charts.setVgap(16);
        charts.add(card("Revenue, last 6 months",
                "Price of the items rented in each month", revenueChart(d.revenueByMonth())), 0, 0);
        charts.add(card("Most rented movies", "Rented items of all time",
                topMoviesChart(d.topMovies())), 1, 0);
        charts.add(card("Overdue items",
                "Not returned by the due date \u2014 call the customer", overdueTable(d)), 0, 1);
        VBox split = new VBox(16,
                meterList("By format", d.itemsByFormat()),
                meterList("By branch", d.itemsByBranch()));
        charts.add(card("Rented items", "All time", split), 1, 1);
        javafx.scene.layout.ColumnConstraints left = new javafx.scene.layout.ColumnConstraints();
        left.setPercentWidth(58);
        javafx.scene.layout.ColumnConstraints right = new javafx.scene.layout.ColumnConstraints();
        right.setPercentWidth(42);
        charts.getColumnConstraints().setAll(left, right);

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

    /** Available copies as a meter against the copies in service. */
    private static VBox copiesTile(Dashboard d) {
        ProgressBar meter = new ProgressBar(d.copiesInService() == 0 ? 0
                : (double) d.copiesAvailable() / d.copiesInService());
        meter.getStyleClass().add("meter");
        meter.setMaxWidth(Double.MAX_VALUE);
        VBox tile = new VBox(4,
                Ui.label(d.copiesAvailable() + " / " + d.copiesInService(), "stat-value"),
                meter,
                Ui.label("Copies available", "stat-label"));
        tile.getStyleClass().add("stat");
        tile.setMinWidth(140);
        return tile;
    }

    private static VBox card(String title, String subtitle, Node body) {
        VBox card = new VBox(4, Ui.label(title, "card-title"), Ui.label(subtitle, "muted"), body);
        card.getStyleClass().add("card");
        VBox.setMargin(body, new javafx.geometry.Insets(8, 0, 0, 0));
        VBox.setVgrow(body, Priority.ALWAYS);
        return card;
    }

    private static BarChart<String, Number> revenueChart(List<CountRow> months) {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setForceZeroInRange(true);
        BarChart<String, Number> chart = new BarChart<>(x, y);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (CountRow month : months) {
            String label = java.time.YearMonth.parse(month.label()).getMonth()
                    .getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            XYChart.Data<String, Number> data = new XYChart.Data<>(label, month.amount());
            tooltip(data, month.label() + ": " + Ui.money(month.amount()) + " \u00b7 "
                    + month.count() + (month.count() == 1 ? " item" : " items"));
            series.getData().add(data);
        }
        chart.getData().add(series);
        style(chart);
        chart.setCategoryGap(28);
        return chart;
    }

    private static BarChart<Number, String> topMoviesChart(List<CountRow> movies) {
        NumberAxis x = new NumberAxis();
        long max = movies.stream().mapToLong(CountRow::count).max().orElse(0);
        x.setAutoRanging(false);
        x.setLowerBound(0);
        x.setUpperBound(max + 1);
        x.setTickUnit(Math.max(1, (max + 1) / 5));
        x.setMinorTickVisible(false);
        CategoryAxis y = new CategoryAxis();
        BarChart<Number, String> chart = new BarChart<>(x, y);
        chart.getStyleClass().add("hbar-chart");
        XYChart.Series<Number, String> series = new XYChart.Series<>();
        // CategoryAxis draws the first category at the bottom: add the most rented last
        for (int i = movies.size() - 1; i >= 0; i--) {
            CountRow movie = movies.get(i);
            XYChart.Data<Number, String> data = new XYChart.Data<>(movie.count(), movie.label());
            tooltip(data, movie.label() + ": " + movie.count()
                    + (movie.count() == 1 ? " item" : " items") + " \u00b7 " + Ui.money(movie.amount()));
            series.getData().add(data);
        }
        chart.getData().add(series);
        style(chart);
        chart.setCategoryGap(14);
        return chart;
    }

    private static void style(BarChart<?, ?> chart) {
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setVerticalGridLinesVisible(false);
        chart.setPrefHeight(250);
        chart.setMinHeight(220);
    }

    private static <X, Y> void tooltip(XYChart.Data<X, Y> data, String text) {
        data.nodeProperty().addListener((obs, old, node) -> {
            if (node != null) {
                Tooltip tooltip = new Tooltip(text);
                tooltip.setShowDelay(javafx.util.Duration.millis(80));
                Tooltip.install(node, tooltip);
            }
        });
    }

    /** Name, bar and figure per row, bars aligned and scaled to the largest. */
    private static VBox meterList(String title, List<CountRow> rows) {
        VBox list = new VBox(8, Ui.section(title));
        long max = rows.stream().mapToLong(CountRow::count).max().orElse(1);
        for (CountRow row : rows) {
            Label name = new Label(row.label());
            name.setMinWidth(90);
            name.setPrefWidth(90);
            ProgressBar bar = new ProgressBar((double) row.count() / max);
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

    private static TableView<OverdueItem> overdueTable(Dashboard d) {
        TableView<OverdueItem> table = new TableView<>(FXCollections.observableArrayList(d.overdue()));
        table.getColumns().setAll(List.of(
                Columns.text("Customer", 130, o -> Ui.fullName(o.rental().customer())),
                Columns.text("Phone", 130, o -> o.rental().customer().phone() == null
                        ? "\u2014" : o.rental().customer().phone()),
                Columns.text("Movie", 150, o -> o.item().copy().movie().title()),
                Columns.node("Late", 90, o -> lateBadge(o, Ui.pill(o.daysOverdue()
                        + (o.daysOverdue() == 1 ? " day" : " days"), "danger")))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Nothing is overdue \u2014 well done!"));
        table.setPrefHeight(230);
        table.setMinHeight(180);
        return table;
    }

    private static Label lateBadge(OverdueItem o, Label pill) {
        Tooltip.install(pill, new Tooltip("Due " + o.item().dueDate()));
        return pill;
    }
}
