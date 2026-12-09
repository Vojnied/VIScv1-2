package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.CopyStatus;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.PriceList;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.CatalogService;

import java.util.List;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Administrator dialog for one copy: add a new copy of a movie (format and
 * branch), or move an existing copy to another branch and change its
 * condition (repair a damaged copy, retire it).
 */
class CopyDialog extends Dialog<MovieCopy> {

    /**
     * @param movie movie of a new copy
     * @param existing the copy to edit, or null to add a new copy of {@code movie}
     */
    CopyDialog(CatalogService catalog, User actor, List<RentalBranch> branches, Movie movie,
               CopyStatus existing) {
        Ui.prepare(this);
        boolean editing = existing != null;
        setTitle(editing ? "Edit copy" : "Add copy");
        setHeaderText(editing ? "Copy #" + existing.copy().id() + " of \u201c" + movie.title() + "\u201d"
                : "New copy of \u201c" + movie.title() + "\u201d");

        ComboBox<Format> format = new ComboBox<>(FXCollections.observableArrayList(Format.values()));
        Ui.textCells(format, f -> f.dbValue() + "  \u00b7  " + Ui.money(PriceList.priceFor(f)) + " per rental");
        ComboBox<RentalBranch> branch = new ComboBox<>(FXCollections.observableArrayList(branches));
        Ui.textCells(branch, RentalBranch::name);
        ComboBox<CopyCondition> condition = new ComboBox<>(
                FXCollections.observableArrayList(CopyCondition.values()));
        Ui.textCells(condition, CopyCondition::dbValue);
        for (ComboBox<?> box : List.of(format, branch, condition)) {
            box.setMaxWidth(Double.MAX_VALUE);
        }

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        if (editing) {
            MovieCopy copy = existing.copy();
            branches.stream().filter(b -> b.id() == copy.branch().id()).findFirst()
                    .ifPresent(branch::setValue);
            condition.setValue(copy.condition());
            grid.addRow(0, Ui.label("Format", "form-label"), new Label(copy.format().dbValue()));
            grid.addRow(1, Ui.label("Branch", "form-label"), branch);
            grid.addRow(2, Ui.label("Condition", "form-label"), condition);
            grid.addRow(3, Ui.label("State now", "form-label"), Ui.copyPill(existing));
        } else {
            format.setValue(Format.DVD);
            if (!branches.isEmpty()) {
                branch.setValue(branches.get(0));
            }
            grid.addRow(0, Ui.label("Format", "form-label"), format);
            grid.addRow(1, Ui.label("Branch", "form-label"), branch);
        }
        GridPane.setHgrow(branch, Priority.ALWAYS);

        Label error = Ui.label("", "form-error");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        Label hint = Ui.label(editing
                ? "Damaged and Retired copies cannot be rented. A rented copy can be changed after it is returned."
                : "A new copy starts in Good condition and is available right away.", "hint");
        hint.setWrapText(true);
        VBox content = new VBox(12, grid, hint, error);
        content.setPrefWidth(420);
        getDialogPane().setContent(content);

        ButtonType save = new ButtonType(editing ? "Save" : "Add copy", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        Button saveButton = (Button) getDialogPane().lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (branch.getValue() == null) {
                    throw new IllegalArgumentException("Choose a branch.");
                }
                setResult(editing
                        ? catalog.updateCopy(actor, existing.copy().id(), branch.getValue().id(),
                                condition.getValue())
                        : catalog.addCopy(actor, movie.id(), branch.getValue().id(), format.getValue()));
            } catch (RuntimeException e) {
                error.setText(e.getMessage());
                error.setVisible(true);
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == save ? getResult() : null);
    }
}
