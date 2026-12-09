package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.util.Optional;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/**
 * The JavaFX window of the application. Services are injected by
 * {@code cz.vsb.fei.jat.FxApp} before launch. The login dialog runs first and
 * decides which tabs the signed-in role may see; logging out returns to it.
 */
public class MovieRentalFxApp extends Application {

    private static String storageLabel;
    private static AuthService authService;
    private static CatalogService catalogService;
    private static CustomerService customerService;
    private static RentalService rentalService;

    public static void bootstrap(String label, AuthService auth, CatalogService catalog,
            CustomerService customers, RentalService rentals) {
        storageLabel = label;
        authService = auth;
        catalogService = catalog;
        customerService = customers;
        rentalService = rentals;
    }

    @Override
    public void start(Stage stage) {
        if (storageLabel == null) {
            throw new IllegalStateException(
                    "MovieRentalFxApp was launched without bootstrap()");
        }
        showLogin(stage);
    }

    private void showLogin(Stage stage) {
        LoginDialog dialog = new LoginDialog(authService);
        Optional<User> result = dialog.showAndWait();
        if (result.isEmpty()) {
            Platform.exit();
            return;
        }
        buildUi(stage, result.get());
    }

    private void buildUi(Stage stage, User user) {
        stage.setTitle("Movie Rental [" + storageLabel + "] - "
                + user.username() + " (" + user.role() + ")");

        MoviesTab moviesTab = new MoviesTab(catalogService, user);
        CustomersTab customersTab = user.isAdmin()
                ? new CustomersTab(user, customerService, catalogService, rentalService)
                : null;
        RentalsTab rentalsTab = new RentalsTab(customerService, rentalService,
                catalogService, user);

        Runnable refreshAll = () -> {
            moviesTab.refresh();
            if (customersTab != null) {
                customersTab.refresh();
            }
            rentalsTab.refresh();
        };
        moviesTab.setOnChange(refreshAll);
        if (customersTab != null) {
            customersTab.setOnChange(refreshAll);
        }
        rentalsTab.setOnChange(refreshAll);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("Movies", moviesTab.pane()));
        if (customersTab != null) {
            tabs.getTabs().add(new Tab("Customers", customersTab.pane()));
        }
        tabs.getTabs().add(new Tab("Rentals", rentalsTab.pane()));

        Label account = new Label("Signed in as " + user.username()
                + " (" + user.role() + ")");
        Button logoutButton = new Button("Log out");
        logoutButton.setOnAction(e -> {
            stage.hide();
            showLogin(stage);
        });
        HBox header = new HBox(12, account, logoutButton);
        header.setPadding(new Insets(8, 12, 8, 12));
        header.setAlignment(Pos.CENTER_LEFT);

        BorderPane root = new BorderPane(tabs);
        root.setTop(header);
        stage.setScene(new Scene(root, 1000, 640));
        stage.show();
        refreshAll.run();
    }
}
