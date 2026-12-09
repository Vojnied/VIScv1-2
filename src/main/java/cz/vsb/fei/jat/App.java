package cz.vsb.fei.jat;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.UnitOfWorkFactories;
import cz.vsb.fei.jat.presentation.console.ConsoleApp;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.service.AuthService;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

//Console entry point: builds the services and starts the text menu
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        Scanner in = new Scanner(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        UnitOfWorkFactory factory = UnitOfWorkFactories.create(config);
        AuthService auth = new AuthService(factory);
        CatalogService catalog = new CatalogService(factory);
        CustomerService customers = new CustomerService(factory);
        RentalService rentals = new RentalService(factory);
        new ConsoleApp(config.storage().name(), auth, catalog, customers, rentals, in, out).run();
    }
}
