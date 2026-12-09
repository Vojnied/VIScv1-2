package cz.vsb.fei.jat.presentation.javafx;

import java.util.function.Function;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Node;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

//Table column factories
final class Columns {

    private Columns() {
    }

    static <S> TableColumn<S, String> text(String title, double width, Function<S, String> textOf) {
        TableColumn<S, String> column = new TableColumn<>(title);
        column.setCellValueFactory(row -> new SimpleStringProperty(textOf.apply(row.getValue())));
        column.setPrefWidth(width);
        column.setMinWidth(Math.min(width, 100));
        return column;
    }

    static <S> TableColumn<S, S> node(String title, double width, Function<S, Node> graphicOf) {
        TableColumn<S, S> column = new TableColumn<>(title);
        column.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue()));
        column.setCellFactory(tableColumn -> new TableCell<>() {
            @Override
            protected void updateItem(S item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : graphicOf.apply(item));
            }
        });
        column.setPrefWidth(width);
        column.setMinWidth(width);
        column.setSortable(false);
        return column;
    }
}
