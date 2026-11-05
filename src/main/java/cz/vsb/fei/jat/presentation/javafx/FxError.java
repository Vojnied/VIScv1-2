package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.DataAccessException;
import cz.vsb.fei.jat.domain.NotFoundException;

import java.util.function.Supplier;

import javafx.scene.control.Alert;

/**
 * Shared error handling for UI actions: service failures (business rules,
 * missing entities, datasource problems) and unexpected runtime errors are
 * shown as alert dialogs instead of crashing the FX thread.
 */
final class FxError {

    private FxError() {
    }

    static void run(Runnable action) {
        call(() -> {
            action.run();
            return Boolean.TRUE;
        });
    }

    /**
     * Runs the action and returns its result, or null when it failed.
     */
    static <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (BusinessRuleException | NotFoundException | DataAccessException e) {
            alert(e.getMessage());
            return null;
        } catch (NumberFormatException e) {
            alert("Please enter a valid number. " + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            alert(e.getMessage());
            return null;
        }
    }

    /**
     * Shows an informational validation message as a dialog.
     */
    static void show(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setHeaderText("Check your input");
        alert.showAndWait();
    }

    private static void alert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR,
                message == null ? "Unexpected error" : message);
        alert.setHeaderText("Operation failed");
        alert.showAndWait();
    }
}
