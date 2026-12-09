package cz.vsb.fei.jat;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.UnitOfWorkFactories;
import cz.vsb.fei.jat.presentation.javafx.MovieRentalFxApp;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.service.AuthService;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;
import cz.vsb.fei.jat.service.ReportService;

import javafx.application.Application;

/**
 * Entry point for the JavaFX UI. Builds the same service stack as the
 * console {@link App} and hands it to the JavaFX application before launch.
 * Units of work own all connections, so the factory itself holds no resources
 * and stays alive for the whole UI lifetime.
 */
public final class FxApp {

    private FxApp() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        UnitOfWorkFactory factory = UnitOfWorkFactories.create(config);
        AuthService auth = new AuthService(factory);
        CatalogService catalog = new CatalogService(factory);
        CustomerService customers = new CustomerService(factory);
        RentalService rentals = new RentalService(factory);
        ReportService reports = new ReportService(factory);
        MovieRentalFxApp.bootstrap(config.storage().name(), auth, catalog, customers, rentals,
                reports);
        Application.launch(MovieRentalFxApp.class, args);
    }
}
