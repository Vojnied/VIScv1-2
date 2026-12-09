package cz.vsb.fei.jat.presentation.console;

import cz.vsb.fei.jat.domain.AccessDeniedException;
import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.AuthenticationException;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.DataAccessException;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.service.AuthService;
import cz.vsb.fei.jat.service.CatalogService;
import cz.vsb.fei.jat.service.CustomerService;
import cz.vsb.fei.jat.service.RentalService;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

public class ConsoleApp {

    private final String storageLabel;
    private final AuthService auth;
    private final CatalogService catalog;
    private final CustomerService customers;
    private final RentalService rentals;
    private final Scanner in;
    private final PrintStream out;

    private User currentUser;
    private boolean running = true;
    private boolean sessionActive;

    public ConsoleApp(String storageLabel, AuthService auth,
                      CatalogService catalog, CustomerService customers,
                      RentalService rentals, Scanner in, PrintStream out) {
        this.storageLabel = storageLabel;
        this.auth = auth;
        this.catalog = catalog;
        this.customers = customers;
        this.rentals = rentals;
        this.in = in;
        this.out = out;
    }

    public void run() {
        out.println("=== Movie Rental ===");
        out.println("Storage: " + storageLabel);
        while (running) {
            User user = loginMenu();
            if (user == null) {
                break;
            }
            currentUser = user;
            sessionActive = true;
            out.println("Signed in as " + user.username() + " (" + user.role() + ").");
            while (running && sessionActive) {
                printMenu();
                String choice = readLine("Choice: ");
                if (choice == null) {
                    running = false;
                    break;
                }
                if (choice.isBlank()) {
                    continue;
                }
                try {
                    handle(choice.trim());
                } catch (AuthenticationException | AccessDeniedException
                         | NotFoundException | DataAccessException e) {
                    out.println("Error: " + e.getMessage());
                } catch (RuntimeException e) {
                    out.println("Error: " + e.getMessage());
                }
            }
            currentUser = null;
        }
        out.println("Bye.");
    }

    /**
     * Returns the signed-in user, or null when the application should exit.
     * Registration signs the new USER in immediately.
     */
    private User loginMenu() {
        while (running) {
            out.println();
            out.println("1) Log in");
            out.println("2) Register");
            out.println("0) Exit");
            String choice = readLine("Choice: ");
            if (choice == null) {
                running = false;
                return null;
            }
            try {
                switch (choice.trim()) {
                    case "1" -> {
                        User user = login();
                        if (user != null) {
                            return user;
                        }
                    }
                    case "2" -> {
                        User user = registerAccount();
                        if (user != null) {
                            return user;
                        }
                    }
                    case "0" -> {
                        running = false;
                        return null;
                    }
                    default -> out.println("Unknown choice: " + choice);
                }
            } catch (AuthenticationException | DataAccessException e) {
                out.println("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                out.println("Error: " + e.getMessage());
            }
        }
        return null;
    }

    private User login() {
        String username = readNonBlank("Username: ");
        if (username == null) {
            return null;
        }
        String password = readNonBlank("Password: ");
        if (password == null) {
            return null;
        }
        return auth.login(username, password);
    }

    private User registerAccount() {
        String username = readNonBlank("New username: ");
        if (username == null) {
            return null;
        }
        String password = readNonBlank("Password: ");
        if (password == null) {
            return null;
        }
        String firstName = readNonBlank("First name: ");
        if (firstName == null) {
            return null;
        }
        String lastName = readNonBlank("Last name: ");
        if (lastName == null) {
            return null;
        }
        String phone = readLine("Phone (optional): ");
        User user = auth.register(username, password, firstName, lastName, phone);
        out.println("Account '" + user.username() + "' registered (customer #"
                + user.customerId() + ").");
        return user;
    }

    private void printMenu() {
        out.println();
        out.println("--- " + currentUser.username() + " (" + currentUser.role() + ") ---");
        if (currentUser.isAdmin()) {
            out.println("1) List movies");
            out.println("2) Movie detail");
            out.println("3) List customers");
            out.println("4) Register customer");
            out.println("5) Rent copies");
            out.println("6) Return item");
            out.println("7) Cancel rental");
            out.println("8) Show active rentals");
            out.println("9) Customer rental history");
        } else {
            out.println("1) List movies");
            out.println("2) Movie detail");
            out.println("3) Rent copies");
            out.println("4) Return my item");
            out.println("5) Cancel my rental");
            out.println("6) Show my active rentals");
            out.println("7) My rental history");
        }
        out.println("L) Log out");
        out.println("0) Exit");
    }

    private void handle(String choice) {
        if (choice.equalsIgnoreCase("L")) {
            sessionActive = false;
            out.println("Signed out.");
            return;
        }
        if (choice.equals("0")) {
            running = false;
            return;
        }
        if (currentUser.isAdmin()) {
            handleAdmin(choice);
        } else {
            handleUser(choice);
        }
    }

    private void handleAdmin(String choice) {
        switch (choice) {
            case "1" -> listMovies();
            case "2" -> showMovieDetail();
            case "3" -> listCustomers();
            case "4" -> registerCustomer();
            case "5" -> rent();
            case "6" -> returnItem();
            case "7" -> cancelRental();
            case "8" -> showRentals(rentals.listActiveRentals(currentUser),
                    "Active rentals");
            case "9" -> customerHistory();
            default -> out.println("Unknown choice: " + choice);
        }
    }

    private void handleUser(String choice) {
        switch (choice) {
            case "1" -> listMovies();
            case "2" -> showMovieDetail();
            case "3" -> rentForSelf();
            case "4" -> returnItem();
            case "5" -> cancelRental();
            case "6" -> showRentals(rentals.listActiveRentals(currentUser),
                    "My active rentals");
            case "7" -> myHistory();
            default -> out.println("Unknown choice: " + choice);
        }
    }

    private void listMovies() {
        List<Movie> movies = catalog.listMovies();
        if (movies.isEmpty()) {
            out.println("No movies in the catalog.");
            return;
        }
        out.println("Movies:");
        for (Movie movie : movies) {
            int available = catalog.listAvailableCopies(movie.id()).size();
            out.printf("  #%d %s (%s, %s min) - %d available%n",
                    movie.id(),
                    movie.title(),
                    movie.releaseYear() == null ? "?" : movie.releaseYear(),
                    movie.durationMinutes() == null ? "?" : movie.durationMinutes(),
                    available);
        }
    }

    private void showMovieDetail() {
        Integer movieId = readInt("Movie id: ");
        if (movieId == null) {
            return;
        }
        MovieDetail detail = catalog.getMovieDetail(movieId);
        Movie movie = detail.movie();
        out.printf("#%d %s (%s, %s min)%n",
                movie.id(),
                movie.title(),
                movie.releaseYear() == null ? "?" : movie.releaseYear(),
                movie.durationMinutes() == null ? "?" : movie.durationMinutes());
        out.println("  Genres: " + joinGenres(detail.genres()));
        out.println("  Actors: " + joinActors(detail.actors()));
        List<MovieCopy> copies = catalog.listCopies(movieId);
        if (copies.isEmpty()) {
            out.println("  No copies.");
            return;
        }
        out.println("  Copies:");
        for (MovieCopy copy : copies) {
            boolean available = catalog.isCopyAvailable(copy.id());
            out.printf("    #%d %s at %s, %s (%s)%n",
                    copy.id(),
                    copy.format().dbValue(),
                    copy.branch().name(),
                    copy.condition().dbValue(),
                    available ? "available" : "not available");
        }
    }

    private void listCustomers() {
        List<Customer> all = customers.listCustomers(currentUser);
        if (all.isEmpty()) {
            out.println("No customers.");
            return;
        }
        out.println("Customers:");
        for (Customer customer : all) {
            out.printf("  #%d %s %s, phone: %s%n",
                    customer.id(),
                    customer.firstName(),
                    customer.lastName(),
                    customer.phone() == null ? "-" : customer.phone());
        }
    }

    private void registerCustomer() {
        String firstName = readNonBlank("First name: ");
        if (firstName == null) {
            return;
        }
        String lastName = readNonBlank("Last name: ");
        if (lastName == null) {
            return;
        }
        String phone = readLine("Phone (optional): ");
        Customer saved = customers.registerCustomer(currentUser,
                new Customer(0, firstName, lastName,
                        phone == null || phone.isBlank() ? null : phone));
        out.println("Registered customer #" + saved.id() + ".");
        String rentNow = readLine(
                "Rent copies for customer #" + saved.id() + " now? (y/n): ");
        if (rentNow != null && (rentNow.equalsIgnoreCase("y")
                || rentNow.equalsIgnoreCase("yes"))) {
            rentFor(saved.id());
        }
    }

    private void rent() {
        listCustomers();
        Integer customerId = readInt("Customer id: ");
        if (customerId == null) {
            return;
        }
        rentFor(customerId);
    }

    private void rentForSelf() {
        if (currentUser.customerId() == null) {
            out.println("This account is not linked to a customer; ask an admin.");
            return;
        }
        rentFor(currentUser.customerId());
    }

    private void rentFor(int customerId) {
        printEmployees();
        Integer employeeId = readInt("Employee id: ");
        if (employeeId == null) {
            return;
        }
        showCopyOverview();
        String rawCopyIds = readLine("Copy ids (comma separated): ");
        if (rawCopyIds == null || rawCopyIds.isBlank()) {
            out.println("No copies entered.");
            return;
        }
        List<Integer> copyIds = new ArrayList<>();
        for (String part : rawCopyIds.split("[,\\s]+")) {
            if (!part.isBlank()) {
                try {
                    copyIds.add(Integer.parseInt(part.trim()));
                } catch (NumberFormatException e) {
                    out.println("Not a copy id: " + part);
                    return;
                }
            }
        }
        Rental rental = rentals.rent(currentUser, customerId, employeeId, copyIds);
        out.println("Rental #" + rental.id() + " created.");
        printRental(rental, LocalDate.now());
    }

    private String readNonBlank(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (line == null) {
                out.println("Cancelled.");
                return null;
            }
            if (!line.isBlank()) {
                return line;
            }
            out.println("This field must not be blank.");
        }
    }

    private void returnItem() {
        showRentals(rentals.listActiveRentals(currentUser), "Active rentals");
        Integer itemId = readInt("Rental item id to return: ");
        if (itemId == null) {
            return;
        }
        RentalItem returned = rentals.returnItem(currentUser, itemId);
        out.println("Item #" + returned.id() + " returned on " + returned.returnDate() + ".");
    }

    private void cancelRental() {
        showRentals(rentals.listActiveRentals(currentUser), "Active rentals");
        Integer rentalId = readInt("Rental id to cancel: ");
        if (rentalId == null) {
            return;
        }
        rentals.cancelRental(currentUser, rentalId);
        out.println("Rental #" + rentalId + " cancelled; its open copies are free again.");
    }

    private void customerHistory() {
        Integer customerId = readInt("Customer id: ");
        if (customerId == null) {
            return;
        }
        Customer customer = customers.getCustomer(currentUser, customerId);
        showRentals(rentals.rentalHistory(currentUser, customerId),
                "Rentals of " + customer.firstName() + " " + customer.lastName());
    }

    private void myHistory() {
        if (currentUser.customerId() == null) {
            out.println("This account is not linked to a customer; ask an admin.");
            return;
        }
        int customerId = currentUser.customerId();
        Customer customer = customers.getCustomer(currentUser, customerId);
        showRentals(rentals.rentalHistory(currentUser, customerId),
                "My rentals (" + customer.firstName() + " " + customer.lastName() + ")");
    }

    private void showRentals(List<Rental> rentalList, String title) {
        if (rentalList.isEmpty()) {
            out.println(title + ": none.");
            return;
        }
        out.println(title + ":");
        LocalDate today = LocalDate.now();
        for (Rental rental : rentalList) {
            printRental(rental, today);
        }
    }

    private void printRental(Rental rental, LocalDate today) {
        out.printf("Rental #%d [%s] %s%n",
                rental.id(), rental.status().dbValue(), rental.rentalDate());
        out.printf("  customer: %s %s%n",
                rental.customer().firstName(), rental.customer().lastName());
        out.printf("  employee: %s %s (%s)%n",
                rental.employee().firstName(), rental.employee().lastName(),
                rental.branch().name());
        if (rental.items().isEmpty()) {
            out.println("  items: none (cancelled)");
        } else {
            out.println("  items:");
            for (RentalItem item : rental.items()) {
                out.printf("    #%d %s [%s, %s] due %s, %s, %s%s%n",
                        item.id(),
                        item.copy().movie().title(),
                        item.copy().format().dbValue(),
                        item.copy().branch().name(),
                        item.dueDate(),
                        item.price().toPlainString(),
                        item.isReturned() ? "returned " + item.returnDate() : "open",
                        item.isOverdue(today) ? " (OVERDUE)" : "");
            }
        }
        out.printf("  total: %s%n", rental.totalPrice().toPlainString());
    }

    private void printEmployees() {
        List<Employee> all = rentals.listEmployees();
        out.println("Employees:");
        for (Employee employee : all) {
            out.printf("  #%d %s %s (%s)%n",
                    employee.id(),
                    employee.firstName(),
                    employee.lastName(),
                    employee.branch().name());
        }
    }

    private void showCopyOverview() {
        out.println("Copies:");
        boolean any = false;
        for (Movie movie : catalog.listMovies()) {
            for (MovieCopy copy : catalog.listCopies(movie.id())) {
                any = true;
                out.printf("  #%d %s [%s, %s], %s (%s)%n",
                        copy.id(),
                        copy.movie().title(),
                        copy.format().dbValue(),
                        copy.branch().name(),
                        copy.condition().dbValue(),
                        catalog.isCopyAvailable(copy.id())
                                ? "available"
                                : "not available");
            }
        }
        if (!any) {
            out.println("  none");
        }
    }

    private String joinActors(List<Actor> actors) {
        if (actors.isEmpty()) {
            return "-";
        }
        return actors.stream()
                .map(actor -> actor.firstName() + " " + actor.lastName())
                .collect(Collectors.joining(", "));
    }

    private String joinGenres(List<Genre> genres) {
        if (genres.isEmpty()) {
            return "-";
        }
        return genres.stream().map(Genre::name).collect(Collectors.joining(", "));
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        if (!in.hasNextLine()) {
            return null;
        }
        String line = in.nextLine();
        if (line == null) {
            return null;
        }
        return line.trim().isEmpty() ? "" : line.trim();
    }

    private Integer readInt(String prompt) {
        String line = readLine(prompt);
        if (line == null || line.isBlank()) {
            out.println("Cancelled.");
            return null;
        }
        try {
            return Integer.valueOf(line);
        } catch (NumberFormatException e) {
            out.println("Not a number: " + line);
            return null;
        }
    }
}
