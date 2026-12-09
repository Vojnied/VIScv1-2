package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Movie catalog: the movie table, the detail pane for the selected movie
 * (genres, cast, copies) and a form for adding a new movie.
 */
class MoviesTab {

    private final CatalogService catalog;
    private final User actor;
    private final BorderPane pane = new BorderPane();
    private final TableView<Movie> table = new TableView<>();
    private final TextArea detailArea = new TextArea();
    private final TextField titleField = new TextField();
    private final TextField yearField = new TextField();
    private final TextField durationField = new TextField();
    private final TextField castField = new TextField();
    private final TextField genresField = new TextField();

    private Runnable changeListener;
    private boolean rendering; // selection listener fires while the list is rebuilt

    MoviesTab(CatalogService catalog, User actor) {
        this.catalog = catalog;
        this.actor = actor;
        detailArea.setEditable(false);
        detailArea.setPrefHeight(150);
        buildTable();
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, movie) -> {
            if (!rendering) {
                FxError.run(() -> showDetail(movie));
            }
        });

        HBox top = new HBox(20, new Label("Movies"), new Button("Detail refresh"));
        top.setPadding(new Insets(10));
        top.setAlignment(Pos.BASELINE_LEFT);
        ((Button) top.getChildren().get(1)).setOnAction(e -> FxError.run(this::busyRefresh));

        BorderPane center = new BorderPane();
        center.setTop(top);
        center.setLeft(table);
        VBox right = new VBox(6, new Label("Selected movie detail"), detailArea);
        right.setPadding(new Insets(10));
        detailArea.setPrefWidth(380);
        VBox.setVgrow(detailArea, Priority.ALWAYS);
        center.setRight(right);
        pane.setCenter(center);

        titleField.setPromptText("Title *");
        yearField.setPromptText("Release year (opt.)");
        durationField.setPromptText("Duration in minutes (opt.)");
        castField.setPromptText("Actor ids, comma separated");
        genresField.setPromptText("Genre ids, comma separated");
        yearField.setPrefWidth(150);
        durationField.setPrefWidth(170);
        castField.setPrefWidth(240);
        genresField.setPrefWidth(240);
        if (actor.isAdmin()) {
            Button addButton = new Button("Add movie");
            addButton.setOnAction(e -> FxError.run(this::addMovie));
            HBox form = new HBox(8, titleField, yearField, durationField,
                    castField, genresField, addButton);
            form.setPadding(new Insets(10));
            pane.setBottom(form);
        }
    }

    void setOnChange(Runnable listener) {
        this.changeListener = listener;
    }

    BorderPane pane() {
        return pane;
    }

    void refresh() {
        int selectedId = selectedMovie() == null ? -1 : selectedMovie().id();
        rendering = true;
        ObservableList<Movie> fresh = FXCollections.observableArrayList(catalog.listMovies());
        table.setItems(fresh);
        table.getSelectionModel().clearSelection();
        fresh.stream().filter(m -> m.id() == selectedId).findFirst()
                .ifPresent(m -> table.getSelectionModel().select(m));
        rendering = false;
        if (table.getSelectionModel().getSelectedItem() != null) {
            FxError.run(() -> showDetail(table.getSelectionModel().getSelectedItem()));
        } else {
            detailArea.setText("Select a movie to see its genres, cast and copies.");
        }
    }

    /**
     * Visible "Detail refresh" action: reloads the list and re-renders the
     * detail pane of the current selection.
     */
    private void busyRefresh() {
        int selectedId = selectedMovie() == null ? -1 : selectedMovie().id();
        table.setItems(FXCollections.observableArrayList(catalog.listMovies()));
        Movie same = table.getItems().stream()
                .filter(m -> m.id() == selectedId)
                .findFirst().orElse(null);
        if (same != null) {
            table.getSelectionModel().select(same);
            FxError.run(() -> showDetail(same));
        } else {
            detailArea.setText("Select a movie to see its genres, cast and copies.");
        }
    }

    private void showDetail(Movie movie) {
        if (movie == null) {
            detailArea.setText("Select a movie to see its genres, cast and copies.");
            return;
        }
        MovieDetail detail = catalog.getMovieDetail(movie.id());
        List<MovieCopy> copies = catalog.listCopies(movie.id());
        StringBuilder text = new StringBuilder();
        text.append("#").append(movie.id()).append(" ").append(movie.title()).append("\n");
        text.append("Genre: ").append(detail.genres().isEmpty()
                ? "-"
                : detail.genres().stream()
                        .map(g -> g.name())
                        .collect(Collectors.joining(", ")))
                .append("\n");
        text.append("Cast: ").append(detail.actors().isEmpty()
                ? "-"
                : detail.actors().stream()
                        .map(a -> a.firstName() + " " + a.lastName())
                        .collect(Collectors.joining(", ")))
                .append("\n");
        text.append("Copies:");
        if (copies.isEmpty()) {
            text.append(" (none)");
        }
        for (MovieCopy copy : copies) {
            boolean available = catalog.isCopyAvailable(copy.id());
            text.append("\n  #").append(copy.id())
                    .append(" ").append(copy.format().dbValue())
                    .append(", ").append(copy.branch().name())
                    .append(", ").append(copy.condition().dbValue())
                    .append(" (").append(available ? "available" : "not available").append(")");
        }
        detailArea.setText(text.toString());
    }

    private void addMovie() {
        String title = titleField.getText();
        Integer year = parseOptionalInt(yearField.getText());
        Integer duration = parseOptionalInt(durationField.getText());
        List<Integer> actorIds = parseIds(castField.getText());
        List<Integer> genreIds = parseIds(genresField.getText());
        catalog.addMovie(actor, new Movie(0, title, year, duration), actorIds, genreIds);
        titleField.clear();
        yearField.clear();
        durationField.clear();
        castField.clear();
        genresField.clear();
        if (changeListener != null) {
            changeListener.run();
        }
    }

    private static Integer parseOptionalInt(String text) {
        String normalized = text == null ? null : text.trim();
        if (normalized == null || normalized.isEmpty()) {
            return null;
        }
        return Integer.valueOf(normalized);
    }

    private static List<Integer> parseIds(String text) {
        List<Integer> ids = new ArrayList<>();
        for (String token : text.split(",")) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                ids.add(Integer.valueOf(trimmed));
            }
        }
        return ids;
    }

    private Movie selectedMovie() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void buildTable() {
        TableColumn<Movie, Integer> idColumn = new TableColumn<>("Id");
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().id()));
        idColumn.setPrefWidth(50);
        TableColumn<Movie, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().title()));
        titleColumn.setPrefWidth(240);
        TableColumn<Movie, String> yearColumn = new TableColumn<>("Year");
        yearColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().releaseYear() == null ? "-"
                        : String.valueOf(row.getValue().releaseYear())));
        yearColumn.setPrefWidth(70);
        TableColumn<Movie, String> durationColumn = new TableColumn<>("Minutes");
        durationColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().durationMinutes() == null ? "-"
                        : String.valueOf(row.getValue().durationMinutes())));
        durationColumn.setPrefWidth(90);
        table.getColumns().setAll(idColumn, titleColumn, yearColumn, durationColumn);
        table.setPlaceholder(new Label("No movies in the catalog yet"));
    }
}
