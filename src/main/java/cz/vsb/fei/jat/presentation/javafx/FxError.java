package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.domain.exception.DataAccessException;
import cz.vsb.fei.jat.domain.exception.NotFoundException;

import java.util.function.Supplier;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

//Runs UI actions and shows their errors in dialogs
final class FxError {

    private FxError() {
    }

    static void run(Runnable action) {
        call(() -> {
            action.run();
            return Boolean.TRUE;
        });
    }

    static <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (BusinessRuleException | NotFoundException | DataAccessException e) {
            showError(e.getMessage());
            return null;
        } catch (NumberFormatException e) {
            showError("Please enter a valid number. " + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            showError(e.getMessage());
            return null;
        }
    }

    static void showWarning(String message) {
        Alert alert = Ui.styleDialog(new Alert(Alert.AlertType.WARNING, message));
        alert.setHeaderText("Check your input");
        alert.showAndWait();
    }

    static boolean confirm(String header, String message, String confirmText) {
        ButtonType confirmType = new ButtonType(confirmText, ButtonBar.ButtonData.OK_DONE);
        Alert alert = Ui.styleDialog(new Alert(Alert.AlertType.CONFIRMATION, message,
                confirmType, ButtonType.CANCEL));
        alert.setHeaderText(header);
        return alert.showAndWait().filter(answer -> answer == confirmType).isPresent();
    }

    private static void showError(String message) {
        Alert alert = Ui.styleDialog(new Alert(Alert.AlertType.ERROR,
                message == null ? "Unexpected error" : message));
        alert.setHeaderText("Operation failed");
        alert.showAndWait();
    }
}
