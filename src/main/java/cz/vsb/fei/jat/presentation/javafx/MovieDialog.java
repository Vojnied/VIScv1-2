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

//Form for adding or editing a movie
class MovieDialog extends Dialog<MovieDetail> {

    private final CatalogService catalogService;
    private final User actor;
    private final FlowPane genreChips = new FlowPane(6, 6);
    private final List<ToggleButton> genreToggles = new ArrayList<>();
    private final ObservableList<ActorRow> actorRows = FXCollections.observableArrayList();
    private final Label castCount = Ui.label("0 selected", "hint");
    private final Label errorLabel = Ui.label("", "form-error");

    MovieDialog(CatalogService catalogService, User actor, MovieSummary existing) {
        this.catalogService = catalogService;
        this.actor = actor;
        Ui.styleDialog(this);
        boolean editing = existing != null;
        setTitle(editing ? "Edit movie" : "Add movie");
        setHeaderText(editing ? "Edit \u201c" + existing.movie().title() + "\u201d"
                : "Add a movie to the catalog");

        TextField titleField = new TextField();
        titleField.setPromptText("e.g. Blade Runner");
        TextField yearField = numberField("e.g. 1982");
        TextField durationField = numberField("minutes");
        HBox yearAndDuration = new HBox(10, yearField, durationField);
        HBox.setHgrow(yearField, Priority.ALWAYS);
        HBox.setHgrow(durationField, Priority.ALWAYS);

        Set<Integer> chosenGenres = editing
                ? existing.genres().stream().map(Genre::id).collect(Collectors.toSet()) : Set.of();
        Set<Integer> chosenActors = editing
                ? existing.actors().stream().map(Actor::id).collect(Collectors.toSet()) : Set.of();
        List<Genre> genreList = FxError.call(catalogService::listGenres);
        for (Genre genre : genreList == null ? List.<Genre>of() : genreList) {
            addGenreChip(genre, chosenGenres.contains(genre.id()));
        }
        List<Actor> actors = FxError.call(catalogService::listActors);
        for (Actor castMember : actors == null ? List.<Actor>of() : actors) {
            addActorRow(castMember, chosenActors.contains(castMember.id()));
        }
        updateCastCount();

        FilteredList<ActorRow> visibleActors = new FilteredList<>(actorRows);
        TextField actorSearch = new TextField();
        ListView<ActorRow> castList = new ListView<>(visibleActors);
        castList.setCellFactory(CheckBoxListCell.forListView(ActorRow::selectedProperty));
        castList.setPrefHeight(170);
        castList.setPlaceholder(new Label("No actor matches"));
        actorSearch.textProperty().addListener((obs, old, text) -> {
            String query = text.trim().toLowerCase(Locale.ROOT);
            visibleActors.setPredicate(row -> row.toString().toLowerCase(Locale.ROOT).contains(query));
        });

        if (editing) {
            Movie movie = existing.movie();
            titleField.setText(movie.title());
            yearField.setText(movie.releaseYear() == null ? "" : movie.releaseYear().toString());
            durationField.setText(movie.durationMinutes() == null ? ""
                    : movie.durationMinutes().toString());
        }

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        grid.addRow(0, Ui.label("Title *", "form-label"), titleField);
        grid.addRow(1, Ui.label("Year / length", "form-label"), yearAndDuration);
        grid.addRow(2, Ui.label("Genres", "form-label"), genreChips);
        grid.add(newGenreForm(), 1, 3);
        grid.addRow(4, Ui.label("Cast", "form-label"), Ui.searchField(actorSearch, "Filter actors"));
        grid.add(castList, 1, 5);
        grid.add(castCount, 1, 6);
        grid.add(newActorForm(), 1, 7);
        GridPane.setHgrow(titleField, Priority.ALWAYS);

        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);

        VBox content = new VBox(12, grid, errorLabel);
        content.setPrefWidth(540);
        getDialogPane().setContent(content);

        ButtonType saveType = new ButtonType(editing ? "Save changes" : "Add movie",
                ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        Button saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Movie movie = new Movie(editing ? existing.movie().id() : 0,
                        titleField.getText().trim(), parseOptionalNumber(yearField.getText()),
                        parseOptionalNumber(durationField.getText()));
                setResult(editing
                        ? catalogService.updateMovie(actor, movie, selectedActorIds(), selectedGenreIds())
                        : catalogService.addMovie(actor, movie, selectedActorIds(), selectedGenreIds()));
            } catch (RuntimeException e) {
                showError(e.getMessage());
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == saveType ? getResult() : null);
        setOnShown(e -> titleField.requestFocus());
    }

    private HBox newGenreForm() {
        TextField nameField = new TextField();
        nameField.setPromptText("New genre");
        nameField.setPrefWidth(160);
        Button add = new Button("Add genre", Ui.icon(Ui.Icons.ADD, 14));
        add.setOnAction(e -> {
            try {
                Genre genre = catalogService.addGenre(actor, nameField.getText());
                addGenreChip(genre, true);
                nameField.clear();
                errorLabel.setVisible(false);
            } catch (RuntimeException ex) {
                showError(ex.getMessage());
            }
        });
        HBox row = new HBox(8, nameField, add);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox newActorForm() {
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First name");
        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Last name");
        firstNameField.setPrefWidth(130);
        lastNameField.setPrefWidth(130);
        Button add = new Button("Add actor", Ui.icon(Ui.Icons.ADD, 14));
        add.setOnAction(e -> {
            try {
                Actor created = catalogService.addActor(actor, firstNameField.getText(),
                        lastNameField.getText());
                addActorRow(created, true);
                updateCastCount();
                firstNameField.clear();
                lastNameField.clear();
                errorLabel.setVisible(false);
            } catch (RuntimeException ex) {
                showError(ex.getMessage());
            }
        });
        HBox row = new HBox(8, firstNameField, lastNameField, add);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void addGenreChip(Genre genre, boolean selected) {
        ToggleButton chip = new ToggleButton(genre.name());
        chip.getStyleClass().setAll("chip-toggle");
        chip.setUserData(genre.id());
        chip.setSelected(selected);
        genreToggles.add(chip);
        genreChips.getChildren().add(chip);
    }

    private void addActorRow(Actor castMember, boolean selected) {
        ActorRow row = new ActorRow(castMember);
        row.selected.set(selected);
        row.selected.addListener((obs, old, value) -> updateCastCount());
        actorRows.add(row);
    }

    private void updateCastCount() {
        castCount.setText(actorRows.stream().filter(ActorRow::isSelected).count() + " selected");
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private static TextField numberField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,4}") ? change : null));
        return field;
    }

    private static Integer parseOptionalNumber(String text) {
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
