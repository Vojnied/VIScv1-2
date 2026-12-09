package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.CopyStatus;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Function;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;
import javafx.util.StringConverter;

/**
 * Small shared building blocks of the JavaFX UI: the stylesheet, icons,
 * status pills, page headers, combo box text cells and toast notifications.
 */
final class Ui {

    static final String STYLESHEET = stylesheet();

    private static Window mainWindow;

    private Ui() {
    }

    private static String stylesheet() {
        URL url = Ui.class.getResource("app.css");
        if (url == null) {
            throw new IllegalStateException("app.css is missing from the classpath");
        }
        return url.toExternalForm();
    }

    static void setMainWindow(Window window) {
        mainWindow = window;
    }

    /**
     * Applies the theme to a dialog and centres it over the main window.
     */
    static <D extends Dialog<?>> D prepare(D dialog) {
        dialog.getDialogPane().getStylesheets().add(STYLESHEET);
        if (mainWindow != null && mainWindow.isShowing() && dialog.getOwner() == null) {
            dialog.initOwner(mainWindow);
        }
        return dialog;
    }

    // ---------- icons (Material Design paths, 24x24 viewbox) ----------

    static final class Icons {
        static final String MOVIE = "M18 4l2 4h-3l-2-4h-2l2 4h-3l-2-4H8l2 4H7L5 4H4c-1.1 0-1.99.9"
                + "-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V4h-4z";
        static final String PEOPLE = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3"
                + "s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3z"
                + "m0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05"
                + " 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
        static final String RECEIPT = "M18 17H6v-2h12v2zm0-4H6v-2h12v2zm0-4H6V7h12v2zM3 22l1.5-1.5L6 22"
                + "l1.5-1.5L9 22l1.5-1.5L12 22l1.5-1.5L15 22l1.5-1.5L18 22l1.5-1.5L21 22V2l-1.5 1.5L18 2"
                + "l-1.5 1.5L15 2l-1.5 1.5L12 2l-1.5 1.5L9 2 7.5 3.5 6 2 4.5 3.5 3 2v20z";
        static final String LOGOUT = "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3"
                + "H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z";
        static final String HISTORY = "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7"
                + " 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21"
                + " 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z";
        static final String REFRESH = "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57"
                + " 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69"
                + "-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z";
        static final String SEARCH = "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09"
                + " 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99"
                + "L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14"
                + " 9.5 14z";
        static final String ADD = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z";
        static final String CART = "M7 18c-1.1 0-1.99.9-1.99 2S5.9 22 7 22s2-.9 2-2-.9-2-2-2zM1 2v2h2l3.6"
                + " 7.59-1.35 2.45c-.16.28-.25.61-.25.96 0 1.1.9 2 2 2h12v-2H7.42c-.14 0-.25-.11-.25-.25"
                + "l.03-.12.9-1.63h7.45c.75 0 1.41-.41 1.75-1.03l3.58-6.49c.08-.14.12-.31.12-.48 0-.55"
                + "-.45-1-1-1H5.21l-.94-2H1zm16 16c-1.1 0-1.99.9-1.99 2s.89 2 1.99 2 2-.9 2-2-.9-2-2-2z";
        static final String UNDO = "M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16"
                + "-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8 12.5 8z";
        static final String CLOSE = "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19"
                + " 12 13.41 17.59 19 19 17.59 13.41 12z";

        static final String DASHBOARD = "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z";
        static final String CHART = "M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z";
        static final String PERSON = "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2"
                + "c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z";
        static final String EDIT = "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39"
                + "-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75"
                + " 1.83-1.83z";
        static final String DELETE = "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5"
                + "l-1 1H5v2h14V4z";
        static final String DOWNLOAD = "M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z";

        private Icons() {
        }
    }

    /**
     * An SVG icon scaled to the given size. The path is wrapped in a Group so
     * the scaled size, not the original 24px, takes part in layout.
     */
    static Node icon(String path, double size) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.getStyleClass().add("icon");
        double scale = size / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        return new Group(svg);
    }

    // ---------- labels ----------

    static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        for (String styleClass : styleClasses) {
            if (styleClass.equals("pill") || styleClass.equals("form-label")) {
                label.setMinWidth(Region.USE_PREF_SIZE); // never truncate these
            }
        }
        return label;
    }

    static Label pill(String text, String kind) {
        return label(text, "pill", "pill-" + kind);
    }

    static Label copyPill(CopyStatus status) {
        String kind = switch (status.copy().condition()) {
            case GOOD -> status.available() ? "success" : "warning";
            case DAMAGED -> "danger";
            case RETIRED -> "muted";
        };
        return pill(status.label(), kind);
    }

    static Label rentalStatusPill(RentalStatus status, boolean overdue) {
        if (status == RentalStatus.ACTIVE && overdue) {
            return pill("Overdue", "danger");
        }
        return switch (status) {
            case ACTIVE -> pill("Active", "info");
            case COMPLETED -> pill("Completed", "success");
            case CANCELLED -> pill("Cancelled", "muted");
        };
    }

    static Label itemStatusPill(RentalItem item, LocalDate today) {
        if (item.isReturned()) {
            return pill("Returned " + item.returnDate(), "muted");
        }
        long days = ChronoUnit.DAYS.between(today, item.dueDate());
        if (days < 0) {
            return pill("Overdue " + (-days) + (days == -1 ? " day" : " days"), "danger");
        }
        if (days == 0) {
            return pill("Due today", "warning");
        }
        return pill("Due in " + days + (days == 1 ? " day" : " days"),
                days <= 2 ? "warning" : "success");
    }

    /**
     * Uppercased small caption above a group of fields or a list.
     */
    static Label section(String text) {
        return label(text.toUpperCase(), "section-label");
    }

    static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /**
     * Page header: title and subtitle on the left, actions on the right.
     */
    static HBox header(String title, String subtitle, Node... actions) {
        VBox titles = new VBox(2, label(title, "page-title"), label(subtitle, "page-subtitle"));
        HBox right = new HBox(8, actions);
        right.setAlignment(Pos.CENTER_RIGHT);
        HBox header = new HBox(16, titles, spacer(), right);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    static StackPane searchField(TextField field, String prompt) {
        field.setPromptText(prompt);
        field.getStyleClass().add("search-field");
        Node icon = icon(Icons.SEARCH, 16);
        StackPane iconBox = new StackPane(icon);
        iconBox.getStyleClass().add("search-icon");
        iconBox.setMouseTransparent(true);
        iconBox.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(iconBox, Pos.CENTER_LEFT);
        StackPane.setMargin(iconBox, new javafx.geometry.Insets(0, 0, 0, 10));
        return new StackPane(field, iconBox);
    }

    /**
     * Uses the same text for the popup list cells, the button cell and the
     * converter of a combo box.
     */
    static <T> void textCells(ComboBox<T> box, Function<T, String> text) {
        box.setCellFactory(lv -> new TextCell<>(text));
        box.setButtonCell(new TextCell<>(text));
        box.setConverter(new StringConverter<>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : text.apply(value);
            }

            @Override
            public T fromString(String string) {
                return null;
            }
        });
    }

    private static final class TextCell<T> extends ListCell<T> {
        private final Function<T, String> text;

        TextCell(Function<T, String> text) {
            this.text = text;
        }

        @Override
        protected void updateItem(T item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? null : text.apply(item));
        }
    }

    // ---------- formatting ----------

    static String money(BigDecimal value) {
        return value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    static String fullName(Customer customer) {
        return customer.firstName() + " " + customer.lastName();
    }

    static String customerText(Customer customer) {
        return fullName(customer) + "  (#" + customer.id() + ")";
    }

    static String employeeText(Employee employee) {
        return employee.firstName() + " " + employee.lastName()
                + "  \u00b7  " + employee.branch().name();
    }

    /**
     * Initials of the first one or two significant words of a title.
     */
    static String initials(String text) {
        StringBuilder initials = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (word.isEmpty() || word.equalsIgnoreCase("the") || word.equalsIgnoreCase("a")) {
                continue;
            }
            initials.append(Character.toUpperCase(word.charAt(0)));
            if (initials.length() == 2) {
                break;
            }
        }
        return initials.length() == 0 ? "?" : initials.toString();
    }

    private static final String[][] POSTER_COLORS = {
            {"#4f46e5", "#7c3aed"}, {"#0ea5e9", "#2563eb"}, {"#f59e0b", "#ef4444"},
            {"#10b981", "#0d9488"}, {"#ec4899", "#8b5cf6"}, {"#64748b", "#1e293b"},
            {"#f97316", "#db2777"}, {"#14b8a6", "#4f46e5"},
    };

    /**
     * A coloured placeholder "poster" with the initials of the title; the
     * colour is picked by the movie id, so neighbouring movies differ.
     */
    static StackPane poster(int movieId, String title, double height, boolean large) {
        String[] colors = POSTER_COLORS[Math.floorMod(movieId, POSTER_COLORS.length)];
        StackPane poster = new StackPane(label(initials(title), "poster-initials"));
        poster.setMinHeight(height);
        poster.setPrefHeight(height);
        String radius = large ? "10" : "11 11 0 0";
        poster.setStyle("-fx-background-color: linear-gradient(to bottom right, "
                + colors[0] + ", " + colors[1] + "); -fx-background-radius: " + radius + ";");
        if (large) {
            poster.getStyleClass().add("poster-large");
        }
        return poster;
    }

    // ---------- toast ----------

    /**
     * A short confirmation shown in the bottom right corner of the main
     * window that fades out by itself.
     */
    static void toast(String message) {
        if (mainWindow == null || !mainWindow.isShowing()) {
            return;
        }
        Label label = new Label(message);
        label.setStyle("-fx-background-color: rgba(17, 24, 39, 0.94); -fx-text-fill: white;"
                + " -fx-padding: 11 18; -fx-background-radius: 10; -fx-font-size: 13px;");
        label.setEffect(new DropShadow(14, Color.rgb(0, 0, 0, 0.25)));
        Popup popup = new Popup();
        popup.getContent().add(label);
        popup.show(mainWindow);
        double width = label.prefWidth(-1);
        double height = label.prefHeight(width);
        popup.setX(mainWindow.getX() + mainWindow.getWidth() - width - 36);
        popup.setY(mainWindow.getY() + mainWindow.getHeight() - height - 36);

        FadeTransition fadeOut = new FadeTransition(Duration.millis(400), label);
        fadeOut.setToValue(0);
        SequentialTransition life = new SequentialTransition(
                new PauseTransition(Duration.seconds(2.8)), fadeOut);
        life.setOnFinished(e -> popup.hide());
        life.play();
    }
}
