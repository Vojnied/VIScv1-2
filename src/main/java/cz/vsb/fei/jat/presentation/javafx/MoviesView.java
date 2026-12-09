package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.CopyStatus;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieSummary;
import cz.vsb.fei.jat.domain.PriceList;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Movie catalog: searchable and filterable grid of movie cards, a detail
 * panel for the selected movie (genres, cast, copies with availability) with
 * a "Rent" shortcut, and for administrators an "Add movie" dialog.
 */
class MoviesView implements View {

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final String ALL_GENRES = "All genres";
    private static final String ALL_FORMATS = "All formats";
    private static final String ALL_BRANCHES = "All branches";

    private final CatalogService catalog;
    private final CustomerService customers;
    private final RentalService rentals;
    private final User actor;

    private final VBox pane = new VBox();
    private final FlowPane grid = new FlowPane(14, 14);
    private final VBox detail = new VBox(12);
    private final TextField search = new TextField();
    private final ComboBox<String> genreFilter = new ComboBox<>();
    private final ComboBox<String> formatFilter = new ComboBox<>();
    private final ComboBox<String> branchFilter = new ComboBox<>();
    private final CheckBox availableOnly = new CheckBox("Available only");
    private final Label resultCount = Ui.label("", "muted");
    private final Map<Integer, Node> cards = new LinkedHashMap<>();

    private List<MovieSummary> all = List.of();
    private Integer selectedId;
    private Runnable changeListener;

    MoviesView(CatalogService catalog, CustomerService customers, RentalService rentals,
               User actor) {
        this.catalog = catalog;
        this.customers = customers;
        this.rentals = rentals;
        this.actor = actor;

        Button refresh = new Button("Refresh", Ui.icon(Ui.Icons.REFRESH, 16));
        refresh.setOnAction(e -> FxError.run(this::refresh));
        List<Node> actions = new ArrayList<>(List.of(refresh));
        if (actor.isAdmin()) {
            Button add = new Button("Add movie", Ui.icon(Ui.Icons.ADD, 16));
            add.getStyleClass().add("primary");
            add.setOnAction(e -> addMovie());
            actions.add(add);
        }
        HBox header = Ui.header("Catalog",
                "Browse movies, check which copies are available and rent them.",
                actions.toArray(Node[]::new));

        StackPane searchBox = Ui.searchField(search, "Search by title or actor");
        searchBox.setPrefWidth(240);
        searchBox.setMinWidth(160);
        HBox.setHgrow(searchBox, Priority.ALWAYS);
        availableOnly.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        resultCount.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        for (ComboBox<String> box : List.of(genreFilter, formatFilter, branchFilter)) {
            box.setPrefWidth(132);
            box.setMinWidth(110);
            box.valueProperty().addListener((obs, old, value) -> applyFilter());
        }
        formatFilter.setItems(FXCollections.observableArrayList(ALL_FORMATS));
        for (Format format : Format.values()) {
            formatFilter.getItems().add(format.dbValue());
        }
        formatFilter.setValue(ALL_FORMATS);
        search.textProperty().addListener((obs, old, value) -> applyFilter());
        availableOnly.selectedProperty().addListener((obs, old, value) -> applyFilter());
        HBox filters = new HBox(10, searchBox, genreFilter, formatFilter, branchFilter,
                availableOnly, resultCount);
        filters.setAlignment(Pos.CENTER_LEFT);

        grid.setPadding(new Insets(2, 6, 12, 2));
        ScrollPane gridScroll = new ScrollPane(grid);
        gridScroll.setFitToWidth(true);
        gridScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        detail.getStyleClass().add("card");
        detail.setPrefWidth(360);
        detail.setMinWidth(360);
        ScrollPane detailScroll = new ScrollPane(detail);
        detailScroll.setFitToWidth(true);
        detailScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        detailScroll.setMinWidth(372);
        detailScroll.setPrefWidth(372);

        BorderPane body = new BorderPane();
        body.setCenter(gridScroll);
        body.setRight(detailScroll);
        BorderPane.setMargin(detailScroll, new Insets(0, 0, 0, 12));
        VBox.setVgrow(body, Priority.ALWAYS);

        pane.getStyleClass().add("page");
        pane.getChildren().addAll(header, filters, body);
        showDetail(null);
    }

    @Override
    public Node pane() {
        return pane;
    }

    @Override
    public void setOnChange(Runnable listener) {
        this.changeListener = listener;
    }

    @Override
    public void refresh() {
        all = catalog.listCatalog();
        refillCombo(genreFilter, ALL_GENRES, all.stream()
                .flatMap(s -> s.genres().stream()).map(Genre::name).toList());
        refillCombo(branchFilter, ALL_BRANCHES, all.stream()
                .flatMap(s -> s.copies().stream()).map(c -> c.copy().branch().name()).toList());
        applyFilter();
    }

    private static void refillCombo(ComboBox<String> box, String allLabel, List<String> values) {
        String previous = box.getValue();
        List<String> items = new ArrayList<>();
        items.add(allLabel);
        items.addAll(new TreeSet<>(values));
        box.setItems(FXCollections.observableArrayList(items));
        box.setValue(items.contains(previous) ? previous : allLabel);
    }

    private void applyFilter() {
        List<MovieSummary> visible = all.stream().filter(this::matches).toList();
        cards.clear();
        grid.getChildren().clear();
        for (MovieSummary summary : visible) {
            Node card = card(summary);
            cards.put(summary.movie().id(), card);
            grid.getChildren().add(card);
        }
        if (visible.isEmpty()) {
            Label empty = Ui.label(all.isEmpty() ? "The catalog is empty."
                    : "No movie matches the filters.", "empty-state");
            empty.setPadding(new Insets(30, 10, 10, 10));
            grid.getChildren().add(empty);
        }
        resultCount.setText(visible.size() + " of " + all.size() + " movies");
        MovieSummary selected = all.stream()
                .filter(s -> Objects.equals(s.movie().id(), selectedId))
                .findFirst().orElse(null);
        showDetail(selected);
    }

    private boolean matches(MovieSummary summary) {
        String text = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        if (!text.isEmpty()) {
            boolean inTitle = summary.movie().title().toLowerCase(Locale.ROOT).contains(text);
            boolean inCast = summary.actors().stream().anyMatch(a ->
                    (a.firstName() + " " + a.lastName()).toLowerCase(Locale.ROOT).contains(text));
            if (!inTitle && !inCast) {
                return false;
            }
        }
        String genre = genreFilter.getValue();
        if (genre != null && !genre.equals(ALL_GENRES)
                && summary.genres().stream().noneMatch(g -> g.name().equals(genre))) {
            return false;
        }
        String format = formatFilter.getValue();
        String branch = branchFilter.getValue();
        boolean anyFormat = format == null || format.equals(ALL_FORMATS);
        boolean anyBranch = branch == null || branch.equals(ALL_BRANCHES);
        if (anyFormat && anyBranch && !availableOnly.isSelected()) {
            return true;
        }
        // format / branch / availability must all hold for at least one copy
        return summary.copies().stream().anyMatch(c ->
                (anyFormat || c.copy().format().dbValue().equals(format))
                        && (anyBranch || c.copy().branch().name().equals(branch))
                        && (!availableOnly.isSelected() || c.available()));
    }

    private Node card(MovieSummary summary) {
        Movie movie = summary.movie();
        Label title = Ui.label(movie.title(), "movie-card-title");
        title.setWrapText(true);
        Label meta = Ui.label(meta(movie), "muted");
        Label genres = Ui.label(summary.genres().isEmpty() ? " "
                : summary.genres().stream().map(Genre::name).collect(Collectors.joining(", ")), "hint");
        int available = summary.availableCount();
        Label availability = available > 0
                ? Ui.pill(available + " of " + summary.copies().size() + " available", "success")
                : Ui.pill(summary.copies().isEmpty() ? "No copies" : "Not available", "muted");
        VBox body = new VBox(4, title, meta, genres, availability);
        body.getStyleClass().add("movie-card-body");

        VBox card = new VBox(Ui.poster(movie.id(), movie.title(), 104, false), body);
        card.getStyleClass().add("movie-card");
        card.setPrefWidth(172);
        card.setMaxWidth(172);
        card.pseudoClassStateChanged(SELECTED, Objects.equals(movie.id(), selectedId));
        card.setOnMouseClicked(e -> select(summary));
        return card;
    }

    private void select(MovieSummary summary) {
        selectedId = summary.movie().id();
        cards.forEach((id, card) -> card.pseudoClassStateChanged(SELECTED, id.equals(selectedId)));
        showDetail(summary);
    }

    private void showDetail(MovieSummary summary) {
        detail.getChildren().clear();
        if (summary == null) {
            Label empty = Ui.label("Select a movie to see its genres, cast and copies.", "empty-state");
            empty.setWrapText(true);
            VBox box = new VBox(12, Ui.icon(Ui.Icons.MOVIE, 40), empty);
            box.setAlignment(Pos.CENTER);
            box.setPadding(new Insets(60, 16, 60, 16));
            box.getStyleClass().add("muted");
            detail.getChildren().add(box);
            return;
        }
        Movie movie = summary.movie();
        Label title = Ui.label(movie.title(), "detail-title");
        title.setWrapText(true);

        FlowPane genreChips = new FlowPane(6, 6);
        if (summary.genres().isEmpty()) {
            genreChips.getChildren().add(Ui.label("No genres", "muted"));
        }
        for (Genre genre : summary.genres()) {
            genreChips.getChildren().add(Ui.label(genre.name(), "chip"));
        }

        VBox cast = new VBox(3);
        if (summary.actors().isEmpty()) {
            cast.getChildren().add(Ui.label("No cast recorded", "muted"));
        }
        for (Actor a : summary.actors()) {
            cast.getChildren().add(new Label(a.firstName() + " " + a.lastName()));
        }

        VBox copies = new VBox(6);
        if (summary.copies().isEmpty()) {
            copies.getChildren().add(Ui.label("No copies in stock", "muted"));
        }
        for (CopyStatus status : summary.copies()) {
            Label format = Ui.label(status.copy().format().dbValue(), "copy-format");
            Label where = Ui.label(status.copy().branch().name() + "  \u00b7  #"
                    + status.copy().id(), "muted");
            Label price = Ui.label(Ui.money(PriceList.priceFor(status.copy().format())), "muted");
            HBox row = new HBox(8, format, where, Ui.spacer(), price, Ui.copyPill(status));
            row.getStyleClass().add("copy-row");
            if (actor.isAdmin()) {
                row.getStyleClass().add("copy-row-editable");
                javafx.scene.control.Tooltip.install(row,
                        new javafx.scene.control.Tooltip("Click to move, repair or retire this copy"));
                row.setOnMouseClicked(e -> editCopy(summary, status));
            }
            copies.getChildren().add(row);
        }

        Button rent = new Button("Rent this movie", Ui.icon(Ui.Icons.CART, 16));
        rent.getStyleClass().add("primary");
        rent.setMaxWidth(Double.MAX_VALUE);
        rent.setDisable(summary.availableCount() == 0);
        rent.setOnAction(e -> rent(summary));
        Label rentHint = Ui.label(summary.availableCount() == 0
                ? "All copies are rented out or unavailable right now."
                : "Rental period is 7 days.", "hint");

        Node copiesHeader = Ui.section("Copies");
        if (actor.isAdmin()) {
            Button addCopy = new Button("Add copy", Ui.icon(Ui.Icons.ADD, 14));
            addCopy.getStyleClass().add("small");
            addCopy.setOnAction(e -> editCopy(summary, null));
            HBox box = new HBox(8, copiesHeader, Ui.spacer(), addCopy);
            box.setAlignment(Pos.CENTER_LEFT);
            copiesHeader = box;
        }

        detail.getChildren().addAll(
                Ui.poster(movie.id(), movie.title(), 150, true),
                title,
                Ui.label(meta(movie), "muted"),
                genreChips);
        if (actor.isAdmin()) {
            Button edit = new Button("Edit", Ui.icon(Ui.Icons.EDIT, 14));
            edit.setOnAction(e -> editMovie(summary));
            Button delete = new Button("Delete", Ui.icon(Ui.Icons.DELETE, 14));
            delete.getStyleClass().add("danger");
            delete.setOnAction(e -> deleteMovie(summary));
            detail.getChildren().add(new HBox(8, edit, delete));
        }
        detail.getChildren().addAll(
                Ui.section("Cast"), cast,
                copiesHeader, copies,
                rent, rentHint);
    }

    private void editMovie(MovieSummary summary) {
        new MovieDialog(catalog, actor, summary).showAndWait().ifPresent(saved -> {
            notifyChange();
            Ui.toast("\u201c" + saved.movie().title() + "\u201d saved");
        });
    }

    private void deleteMovie(MovieSummary summary) {
        String title = summary.movie().title();
        boolean confirmed = FxError.confirm("Delete \u201c" + title + "\u201d?",
                "The movie, its cast and genres are removed from the catalog. Only a movie "
                        + "without copies can be deleted; retire the copies of an older movie instead.",
                "Delete movie");
        if (!confirmed) {
            return;
        }
        Boolean deleted = FxError.call(() -> {
            catalog.deleteMovie(actor, summary.movie().id());
            return Boolean.TRUE;
        });
        if (deleted != null) {
            selectedId = null;
            notifyChange();
            Ui.toast("\u201c" + title + "\u201d deleted");
        }
    }

    /** Edits a copy, or adds a new copy of the movie when {@code status} is null. */
    private void editCopy(MovieSummary summary, CopyStatus status) {
        List<cz.vsb.fei.jat.domain.RentalBranch> branches = FxError.call(rentals::listBranches);
        if (branches == null) {
            return;
        }
        new CopyDialog(catalog, actor, branches, summary.movie(), status).showAndWait()
                .ifPresent(copy -> {
                    notifyChange();
                    Ui.toast(status == null
                            ? "Copy #" + copy.id() + " added (" + copy.format().dbValue() + ", "
                            + copy.branch().name() + ")"
                            : "Copy #" + copy.id() + " saved \u00b7 " + copy.condition().dbValue()
                            + ", " + copy.branch().name());
                });
    }

    private void rent(MovieSummary summary) {
        List<Integer> preselected = List.of(summary.availableCopies().get(0).copy().id());
        RentDialog dialog = new RentDialog(rentals, customers, catalog, actor, null, preselected);
        dialog.showAndWait().ifPresent(this::afterRental);
    }

    private void afterRental(Rental rental) {
        notifyChange();
        Ui.toast("Rental #" + rental.id() + " created \u00b7 total " + Ui.money(rental.totalPrice()));
    }

    private void addMovie() {
        MovieDialog dialog = new MovieDialog(catalog, actor, null);
        dialog.showAndWait().ifPresent(created -> {
            selectedId = created.movie().id();
            notifyChange();
            Ui.toast("\u201c" + created.movie().title() + "\u201d added to the catalog");
        });
    }

    private void notifyChange() {
        if (changeListener != null) {
            changeListener.run();
        } else {
            FxError.run(this::refresh);
        }
    }

    private static String meta(Movie movie) {
        List<String> parts = new ArrayList<>();
        if (movie.releaseYear() != null) {
            parts.add(String.valueOf(movie.releaseYear()));
        }
        if (movie.durationMinutes() != null) {
            parts.add(movie.durationMinutes() + " min");
        }
        return parts.isEmpty() ? "Year and length unknown" : String.join("  \u00b7  ", parts);
    }
}
