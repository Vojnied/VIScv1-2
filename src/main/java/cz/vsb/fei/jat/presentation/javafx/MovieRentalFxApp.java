package cz.vsb.fei.jat.presentation.javafx;

import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

/**
 * The JavaFX window of the application. Services are injected by
 * {@code cz.vsb.fei.jat.FxApp} before launch; this class builds the tabs and
 * keeps every view in sync after a mutation succeeds.
 */
public class MovieRentalFxApp extends Application {

    private static String storageLabel;
    private static CatalogService catalogService;
    private static CustomerService customerService;
    private static RentalService rentalService;

    public static void bootstrap(String label, CatalogService catalog,
            CustomerService customers, RentalService rentals) {
        storageLabel = label;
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
        stage.setTitle("Movie Rental [" + storageLabel + "]");

        MoviesTab moviesTab = new MoviesTab(catalogService);
        CustomersTab customersTab = new CustomersTab(customerService, catalogService,
                rentalService);
        RentalsTab rentalsTab = new RentalsTab(customerService, rentalService, catalogService);
        Runnable refreshAll = () -> {
            moviesTab.refresh();
            customersTab.refresh();
            rentalsTab.refresh();
        };
        moviesTab.setOnChange(refreshAll);
        customersTab.setOnChange(refreshAll);
        rentalsTab.setOnChange(refreshAll);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("Movies", moviesTab.pane()));
        tabs.getTabs().add(new Tab("Customers", customersTab.pane()));
        tabs.getTabs().add(new Tab("Rentals", rentalsTab.pane()));

        stage.setScene(new Scene(tabs, 1000, 640));
        stage.show();
        refreshAll.run();
    }
}
