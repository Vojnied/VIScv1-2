package cz.vsb.fei.jat;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.RepositoryFactories;
import cz.vsb.fei.jat.presentation.javafx.MovieRentalFxApp;
import cz.vsb.fei.jat.repository.RepositoryFactory;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import javafx.application.Application;

/**
 * Entry point for the JavaFX UI. Builds the same service stack as the
 * console {@link App} and hands it to the JavaFX application before launch.
 * The repository factory stays open for the whole UI lifetime and is closed
 * here once the JavaFX stage exits.
 */
public final class FxApp {

    private FxApp() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        try (RepositoryFactory factory = RepositoryFactories.create(config)) {
            CatalogService catalog = new CatalogService(factory.movies(), factory.copies());
            CustomerService customers = new CustomerService(factory.customers());
            RentalService rentals = new RentalService(
                    factory.rentals(), factory.customers(), factory.employees(),
                    factory.copies(), factory.transactions());
            MovieRentalFxApp.bootstrap(config.storage().name(), catalog, customers, rentals);
            Application.launch(MovieRentalFxApp.class, args);
        }
    }
}
