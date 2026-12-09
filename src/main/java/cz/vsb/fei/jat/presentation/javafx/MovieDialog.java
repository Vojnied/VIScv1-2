package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.MovieSummary;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Administrator form for a new movie or for editing an existing one: title,
 * optional year and length, genres picked as chips and cast picked from a
 * searchable checklist. A missing actor or genre can be added to the
 * catalogue right in the form. Errors are shown inline and keep the dialog
 * open.
 */
class MovieDialog extends Dialog<MovieDetail> {

    private final CatalogService catalog;
    private final User actor;
    private final FlowPane genres = new FlowPane(6, 6);
    private final List<ToggleButton> genreToggles = new ArrayList<>();
    private final ObservableList<ActorRow> actorRows = FXCollections.observableArrayList();
    private final Label castCount = Ui.label("0 selected", "hint");
    private final Label error = Ui.label("", "form-error");

    /**
     * @param existing the movie to edit, or null for a new movie
     */
    MovieDialog(CatalogService catalog, User actor, MovieSummary existing) {
        this.catalog = catalog;
        this.actor = actor;
        Ui.prepare(this);
        boolean editing = existing != null;
        setTitle(editing ? "Edit movie" : "Add movie");
        setHeaderText(editing ? "Edit \u201c" + existing.movie().title() + "\u201d"
                : "Add a movie to the catalog");

        TextField title = new TextField();
        title.setPromptText("e.g. Blade Runner");
        TextField year = numberField("e.g. 1982");
        TextField duration = numberField("minutes");
        HBox numbers = new HBox(10, year, duration);
        HBox.setHgrow(year, Priority.ALWAYS);
        HBox.setHgrow(duration, Priority.ALWAYS);

        Set<Integer> chosenGenres = editing
                ? existing.genres().stream().map(Genre::id).collect(Collectors.toSet()) : Set.of();
        Set<Integer> chosenActors = editing
                ? existing.actors().stream().map(Actor::id).collect(Collectors.toSet()) : Set.of();
        List<Genre> genreList = FxError.call(catalog::listGenres);
        for (Genre genre : genreList == null ? List.<Genre>of() : genreList) {
            addGenreChip(genre, chosenGenres.contains(genre.id()));
        }
        List<Actor> actors = FxError.call(catalog::listActors);
        for (Actor a : actors == null ? List.<Actor>of() : actors) {
            addActorRow(a, chosenActors.contains(a.id()));
        }
        updateCastCount();

        FilteredList<ActorRow> filtered = new FilteredList<>(actorRows);
        TextField actorSearch = new TextField();
        ListView<ActorRow> cast = new ListView<>(filtered);
        cast.setCellFactory(CheckBoxListCell.forListView(ActorRow::selectedProperty));
        cast.setPrefHeight(170);
        cast.setPlaceholder(new Label("No actor matches"));
        actorSearch.textProperty().addListener((obs, old, text) -> {
            String needle = text.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(row -> row.toString().toLowerCase(Locale.ROOT).contains(needle));
        });

        if (editing) {
            Movie movie = existing.movie();
            title.setText(movie.title());
            year.setText(movie.releaseYear() == null ? "" : movie.releaseYear().toString());
            duration.setText(movie.durationMinutes() == null ? "" : movie.durationMinutes().toString());
        }

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        grid.addRow(0, Ui.label("Title *", "form-label"), title);
        grid.addRow(1, Ui.label("Year / length", "form-label"), numbers);
        grid.addRow(2, Ui.label("Genres", "form-label"), genres);
        grid.add(newGenreRow(), 1, 3);
        grid.addRow(4, Ui.label("Cast", "form-label"), Ui.searchField(actorSearch, "Filter actors"));
        grid.add(cast, 1, 5);
        grid.add(castCount, 1, 6);
        grid.add(newActorRow(), 1, 7);
        GridPane.setHgrow(title, Priority.ALWAYS);

        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);

        VBox content = new VBox(12, grid, error);
        content.setPrefWidth(540);
        getDialogPane().setContent(content);

        ButtonType save = new ButtonType(editing ? "Save changes" : "Add movie",
                ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        Button saveButton = (Button) getDialogPane().lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Movie movie = new Movie(editing ? existing.movie().id() : 0, title.getText().trim(),
                        parse(year.getText()), parse(duration.getText()));
                setResult(editing
                        ? catalog.updateMovie(actor, movie, selectedActorIds(), selectedGenreIds())
                        : catalog.addMovie(actor, movie, selectedActorIds(), selectedGenreIds()));
            } catch (RuntimeException e) {
                showError(e.getMessage());
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == save ? getResult() : null);
        setOnShown(e -> title.requestFocus());
    }

    private HBox newGenreRow() {
        TextField name = new TextField();
        name.setPromptText("New genre");
        name.setPrefWidth(160);
        Button add = new Button("Add genre", Ui.icon(Ui.Icons.ADD, 14));
        add.setOnAction(e -> {
            try {
                Genre genre = catalog.addGenre(actor, name.getText());
                addGenreChip(genre, true);
                name.clear();
                error.setVisible(false);
            } catch (RuntimeException ex) {
                showError(ex.getMessage());
            }
        });
        HBox row = new HBox(8, name, add);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox newActorRow() {
        TextField first = new TextField();
        first.setPromptText("First name");
        TextField last = new TextField();
        last.setPromptText("Last name");
        first.setPrefWidth(130);
        last.setPrefWidth(130);
        Button add = new Button("Add actor", Ui.icon(Ui.Icons.ADD, 14));
        add.setOnAction(e -> {
            try {
                Actor created = catalog.addActor(actor, first.getText(), last.getText());
                addActorRow(created, true);
                updateCastCount();
                first.clear();
                last.clear();
                error.setVisible(false);
            } catch (RuntimeException ex) {
                showError(ex.getMessage());
            }
        });
        HBox row = new HBox(8, first, last, add);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void addGenreChip(Genre genre, boolean selected) {
        ToggleButton chip = new ToggleButton(genre.name());
        chip.getStyleClass().setAll("chip-toggle");
        chip.setUserData(genre.id());
        chip.setSelected(selected);
        genreToggles.add(chip);
        genres.getChildren().add(chip);
    }

    private void addActorRow(Actor a, boolean selected) {
        ActorRow row = new ActorRow(a);
        row.selected.set(selected);
        row.selected.addListener((obs, old, value) -> updateCastCount());
        actorRows.add(row);
    }

    private void updateCastCount() {
        castCount.setText(actorRows.stream().filter(ActorRow::isSelected).count() + " selected");
    }

    private void showError(String message) {
        error.setText(message);
        error.setVisible(true);
    }

    private static TextField numberField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,4}") ? change : null));
        return field;
    }

    private static Integer parse(String text) {
        return text == null || text.isBlank() ? null : Integer.valueOf(text.trim());
    }

    private List<Integer> selectedGenreIds() {
        return genreToggles.stream()
                .filter(ToggleButton::isSelected)
                .map(toggle -> (Integer) toggle.getUserData())
                .toList();
    }

    private List<Integer> selectedActorIds() {
        return actorRows.stream().filter(ActorRow::isSelected).map(row -> row.actor.id()).toList();
    }

    private static final class ActorRow {
        private final Actor actor;
        private final BooleanProperty selected = new SimpleBooleanProperty(false);

        ActorRow(Actor actor) {
            this.actor = actor;
        }

        BooleanProperty selectedProperty() {
            return selected;
        }

        boolean isSelected() {
            return selected.get();
        }

        @Override
        public String toString() {
            return actor.firstName() + " " + actor.lastName();
        }
    }
}
