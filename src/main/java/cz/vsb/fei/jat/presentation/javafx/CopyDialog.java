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

//Form for adding or editing a copy
class CopyDialog extends Dialog<MovieCopy> {

    CopyDialog(CatalogService catalogService, User actor, List<RentalBranch> branches, Movie movie,
               CopyStatus existing) {
        Ui.styleDialog(this);
        boolean editing = existing != null;
        setTitle(editing ? "Edit copy" : "Add copy");
        setHeaderText(editing ? "Copy #" + existing.copy().id() + " of \u201c" + movie.title() + "\u201d"
                : "New copy of \u201c" + movie.title() + "\u201d");

        ComboBox<Format> formatBox = new ComboBox<>(FXCollections.observableArrayList(Format.values()));
        Ui.textCells(formatBox, format -> format.dbValue() + "  \u00b7  "
                + Ui.money(PriceList.priceFor(format)) + " per rental");
        ComboBox<RentalBranch> branchBox = new ComboBox<>(FXCollections.observableArrayList(branches));
        Ui.textCells(branchBox, RentalBranch::name);
        ComboBox<CopyCondition> conditionBox = new ComboBox<>(
                FXCollections.observableArrayList(CopyCondition.values()));
        Ui.textCells(conditionBox, CopyCondition::dbValue);
        for (ComboBox<?> box : List.of(formatBox, branchBox, conditionBox)) {
            box.setMaxWidth(Double.MAX_VALUE);
        }

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        if (editing) {
            MovieCopy copy = existing.copy();
            branches.stream().filter(branch -> branch.id() == copy.branch().id()).findFirst()
                    .ifPresent(branchBox::setValue);
            conditionBox.setValue(copy.condition());
            grid.addRow(0, Ui.label("Format", "form-label"), new Label(copy.format().dbValue()));
            grid.addRow(1, Ui.label("Branch", "form-label"), branchBox);
            grid.addRow(2, Ui.label("Condition", "form-label"), conditionBox);
            grid.addRow(3, Ui.label("State now", "form-label"), Ui.copyPill(existing));
        } else {
            formatBox.setValue(Format.DVD);
            if (!branches.isEmpty()) {
                branchBox.setValue(branches.get(0));
            }
            grid.addRow(0, Ui.label("Format", "form-label"), formatBox);
            grid.addRow(1, Ui.label("Branch", "form-label"), branchBox);
        }
        GridPane.setHgrow(branchBox, Priority.ALWAYS);

        Label errorLabel = Ui.label("", "form-error");
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        Label hint = Ui.label(editing
                ? "Damaged and Retired copies cannot be rented. A rented copy can be changed after it is returned."
                : "A new copy starts in Good condition and is available right away.", "hint");
        hint.setWrapText(true);
        VBox content = new VBox(12, grid, hint, errorLabel);
        content.setPrefWidth(420);
        getDialogPane().setContent(content);

        ButtonType saveType = new ButtonType(editing ? "Save" : "Add copy", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        Button saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (branchBox.getValue() == null) {
                    throw new IllegalArgumentException("Choose a branch.");
                }
                int branchId = branchBox.getValue().id();
                setResult(editing
                        ? catalogService.updateCopy(actor, existing.copy().id(), branchId,
                                conditionBox.getValue())
                        : catalogService.addCopy(actor, movie.id(), branchId, formatBox.getValue()));
            } catch (RuntimeException e) {
                errorLabel.setText(e.getMessage());
                errorLabel.setVisible(true);
                event.consume();
            }
        });
        setResultConverter(buttonType -> buttonType == saveType ? getResult() : null);
    }
}
