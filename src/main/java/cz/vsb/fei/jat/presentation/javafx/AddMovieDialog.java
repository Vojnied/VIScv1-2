package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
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
 * Administrator form for a new movie: title, optional year and length, genres
 * picked as chips and cast picked from a searchable checklist. Errors from
 * {@link CatalogService#addMovie} are shown inline and keep the dialog open.
 */
class AddMovieDialog extends Dialog<MovieDetail> {

    private final List<ToggleButton> genreToggles = new ArrayList<>();
    private final List<ActorRow> actorRows = new ArrayList<>();

    AddMovieDialog(CatalogService catalog, User actor) {
        Ui.prepare(this);
        setTitle("Add movie");
        setHeaderText("Add a movie to the catalog");

        TextField title = new TextField();
        title.setPromptText("e.g. Blade Runner");
        TextField year = numberField("e.g. 1982");
        TextField duration = numberField("minutes");
        HBox numbers = new HBox(10, year, duration);
        HBox.setHgrow(year, Priority.ALWAYS);
        HBox.setHgrow(duration, Priority.ALWAYS);

        FlowPane genres = new FlowPane(6, 6);
        List<Genre> genreList = FxError.call(catalog::listGenres);
        for (Genre genre : genreList == null ? List.<Genre>of() : genreList) {
            ToggleButton chip = new ToggleButton(genre.name());
            chip.getStyleClass().setAll("chip-toggle");
            chip.setUserData(genre.id());
            genreToggles.add(chip);
            genres.getChildren().add(chip);
        }

        List<Actor> actors = FxError.call(catalog::listActors);
        for (Actor a : actors == null ? List.<Actor>of() : actors) {
            actorRows.add(new ActorRow(a));
        }
        FilteredList<ActorRow> filtered = new FilteredList<>(
                FXCollections.observableArrayList(actorRows));
        TextField actorSearch = new TextField();
        ListView<ActorRow> cast = new ListView<>(filtered);
        cast.setCellFactory(CheckBoxListCell.forListView(ActorRow::selectedProperty));
        cast.setPrefHeight(170);
        cast.setPlaceholder(new Label("No actor matches"));
        actorSearch.textProperty().addListener((obs, old, text) -> {
            String needle = text.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(row -> row.toString().toLowerCase(Locale.ROOT).contains(needle));
        });
        Label castCount = Ui.label("0 selected", "hint");
        actorRows.forEach(row -> row.selectedProperty().addListener((obs, old, value) ->
                castCount.setText(actorRows.stream().filter(ActorRow::isSelected).count()
                        + " selected")));

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        grid.addRow(0, Ui.label("Title *", "form-label"), title);
        grid.addRow(1, Ui.label("Year / length", "form-label"), numbers);
        grid.addRow(2, Ui.label("Genres", "form-label"), genres);
        grid.addRow(3, Ui.label("Cast", "form-label"), Ui.searchField(actorSearch, "Filter actors"));
        grid.add(cast, 1, 4);
        grid.add(castCount, 1, 5);
        GridPane.setHgrow(title, Priority.ALWAYS);

        Label error = Ui.label("", "form-error");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);

        VBox content = new VBox(12, grid, error);
        content.setPrefWidth(520);
        getDialogPane().setContent(content);

        ButtonType add = new ButtonType("Add movie", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(add, ButtonType.CANCEL);
        Button addButton = (Button) getDialogPane().lookupButton(add);
        addButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Movie movie = new Movie(0, title.getText().trim(),
                        parse(year.getText()), parse(duration.getText()));
                setResult(catalog.addMovie(actor, movie, selectedActorIds(), selectedGenreIds()));
            } catch (RuntimeException e) {
                error.setText(e.getMessage());
                error.setVisible(true);
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == add ? getResult() : null);
        setOnShown(e -> title.requestFocus());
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
