package cz.vsb.fei.jat;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.RepositoryFactories;
import cz.vsb.fei.jat.presentation.console.ConsoleApp;
import cz.vsb.fei.jat.repository.RepositoryFactory;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public final class App {

    private App() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        Scanner in = new Scanner(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        try (RepositoryFactory factory = RepositoryFactories.create(config)) {
            CatalogService catalog = new CatalogService(factory.movies(), factory.copies());
            CustomerService customers = new CustomerService(factory.customers());
            RentalService rentals = new RentalService(
                    factory.rentals(), factory.customers(), factory.employees(),
                    factory.copies(), factory.transactions());
            new ConsoleApp(config.storage().name(), catalog, customers, rentals, in, out).run();
        }
    }
}
