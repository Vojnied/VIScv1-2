package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;
import cz.vsb.fei.jat.service.ReportService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * The JavaFX window of the application. Services are injected by
 * {@code cz.vsb.fei.jat.FxApp} before launch. The sign-in page comes first;
 * the shell (sidebar + pages) then shows only the pages the signed-in role
 * may use, and logging out returns to the sign-in page.
 */
public class MovieRentalFxApp extends Application {

    private static String storageLabel;
    private static AuthService authService;
    private static CatalogService catalogService;
    private static CustomerService customerService;
    private static RentalService rentalService;
    private static ReportService reportService;

    private Stage stage;

    public static void bootstrap(String label, AuthService auth, CatalogService catalog,
            CustomerService customers, RentalService rentals, ReportService reports) {
        storageLabel = label;
        authService = auth;
        catalogService = catalog;
        customerService = customers;
        rentalService = rentals;
        reportService = reports;
    }

    @Override
    public void start(Stage primaryStage) {
        if (storageLabel == null) {
            throw new IllegalStateException(
                    "MovieRentalFxApp was launched without bootstrap()");
        }
        this.stage = primaryStage;
        Ui.setMainWindow(stage);
        stage.setMinWidth(1080);
        stage.setMinHeight(680);
        showLogin();
        stage.show();
    }

    private void showLogin() {
        stage.setTitle("Movie Rental \u2014 sign in");
        setRoot(new LoginView(authService, storageLabel, this::showShell).root());
    }

    private void setRoot(Parent root) {
        if (stage.getScene() == null) {
            Scene scene = new Scene(root, 1240, 780);
            scene.getStylesheets().add(Ui.STYLESHEET);
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
    }

    private void showShell(User user) {
        stage.setTitle("Movie Rental [" + storageLabel + "] \u2014 " + user.username());

        Map<ToggleButton, View> pages = new LinkedHashMap<>();
        List<View> views = new ArrayList<>();
        if (user.isAdmin()) {
            DashboardView dashboard = new DashboardView(reportService, user);
            pages.put(navButton("Dashboard", Ui.Icons.DASHBOARD), dashboard);
            views.add(dashboard);
        }
        MoviesView movies = new MoviesView(catalogService, customerService, rentalService, user);
        pages.put(navButton("Catalog", Ui.Icons.MOVIE), movies);
        views.add(movies);
        if (user.isAdmin()) {
            CustomersView customers = new CustomersView(user, customerService,
                    catalogService, rentalService);
            pages.put(navButton("Customers", Ui.Icons.PEOPLE), customers);
            views.add(customers);
        }
        RentalsView rentals = new RentalsView(customerService, rentalService,
                catalogService, user);
        pages.put(navButton(user.isAdmin() ? "Rentals" : "My rentals", Ui.Icons.RECEIPT), rentals);
        views.add(rentals);
        if (user.isAdmin()) {
            ReportsView reports = new ReportsView(reportService, user);
            pages.put(navButton("Reports", Ui.Icons.CHART), reports);
            views.add(reports);
        }
        ProfileView profile = new ProfileView(authService, customerService, rentalService, user);
        pages.put(navButton(user.isAdmin() ? "Account" : "My profile", Ui.Icons.PERSON), profile);
        views.add(profile);

        Runnable refreshAll = () -> views.forEach(view -> FxError.run(view::refresh));
        views.forEach(view -> view.setOnChange(refreshAll));

        StackPane content = new StackPane();
        ToggleGroup group = new ToggleGroup();
        group.getToggles().addAll(pages.keySet());
        group.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                group.selectToggle(old); // keep one page always selected
                return;
            }
            View view = pages.get((ToggleButton) selected);
            content.getChildren().setAll(view.pane());
            FxError.run(view::refresh);
        });

        BorderPane root = new BorderPane(content);
        root.setLeft(sidebar(user, pages.keySet()));
        setRoot(root);
        Toggle first = pages.keySet().iterator().next();
        group.selectToggle(first);
    }

    private VBox sidebar(User user, Iterable<ToggleButton> navButtons) {
        HBox brand = new HBox(10, Ui.icon(Ui.Icons.MOVIE, 26), Ui.label("Movie Rental", "brand"));
        brand.getStyleClass().add("brand-icon");
        brand.setAlignment(Pos.CENTER_LEFT);
        VBox brandBox = new VBox(2, brand, Ui.label("storage: " + storageLabel, "brand-sub"));
        brandBox.setPadding(new javafx.geometry.Insets(0, 8, 0, 8));

        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);
        sidebar.setMinWidth(220);
        sidebar.getChildren().addAll(brandBox, Ui.section("Menu"));
        navButtons.forEach(sidebar.getChildren()::add);
        sidebar.getChildren().addAll(Ui.spacer(), userCard(user));
        return sidebar;
    }

    private HBox userCard(User user) {
        Label avatar = Ui.label(user.username().substring(0, 1).toUpperCase(), "avatar");
        Label name = Ui.label(user.username(), "user-name");
        Label role = Ui.pill(user.isAdmin() ? "Admin" : "Customer", "info");
        Tooltip.install(role, new Tooltip(user.isAdmin()
                ? rentalService.employeeOf(user).map(e -> "Works as " + e.firstName() + " "
                        + e.lastName() + " (" + e.branch().name() + ")")
                        .orElse("Administrator, not linked to an employee")
                : "Customer account"));
        VBox who = new VBox(3, name, role);
        rentalService.employeeOf(user).ifPresent(employee ->
                who.getChildren().add(Ui.label(employee.branch().name(), "user-sub")));
        Button logout = new Button();
        logout.setGraphic(Ui.icon(Ui.Icons.LOGOUT, 18));
        logout.getStyleClass().setAll("icon-button");
        logout.setTooltip(new Tooltip("Log out"));
        logout.setOnAction(e -> showLogin());
        HBox card = new HBox(10, avatar, who, Ui.spacer(), logout);
        card.getStyleClass().add("user-card");
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    private static ToggleButton navButton(String text, String iconPath) {
        ToggleButton button = new ToggleButton(text, Ui.icon(iconPath, 18));
        button.getStyleClass().setAll("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }
}
