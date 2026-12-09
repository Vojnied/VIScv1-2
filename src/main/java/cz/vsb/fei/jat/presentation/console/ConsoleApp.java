package cz.vsb.fei.jat.presentation.console;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.AccessDeniedException;
import cz.vsb.fei.jat.domain.exception.AuthenticationException;
import cz.vsb.fei.jat.domain.exception.DataAccessException;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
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

//Text menu version of the application
public class ConsoleApp {

    private final String storageLabel;
    private final AuthService authService;
    private final CatalogService catalogService;
    private final CustomerService customerService;
    private final RentalService rentalService;
    private final Scanner in;
    private final PrintStream out;

    private User currentUser;
    private boolean running = true;
    private boolean sessionActive;

    public ConsoleApp(String storageLabel, AuthService authService,
                      CatalogService catalogService, CustomerService customerService,
                      RentalService rentalService, Scanner in, PrintStream out) {
        this.storageLabel = storageLabel;
        this.authService = authService;
        this.catalogService = catalogService;
        this.customerService = customerService;
        this.rentalService = rentalService;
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
                    handleChoice(choice.trim());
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
        return authService.login(username, password);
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
        User user = authService.register(username, password, firstName, lastName, phone);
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

    private void handleChoice(String choice) {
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
            case "5" -> rentForCustomer();
            case "6" -> returnItem();
            case "7" -> cancelRental();
            case "8" -> showRentals(rentalService.listActiveRentals(currentUser),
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
            case "6" -> showRentals(rentalService.listActiveRentals(currentUser),
                    "My active rentals");
            case "7" -> myHistory();
            default -> out.println("Unknown choice: " + choice);
        }
    }

    private void listMovies() {
        List<Movie> movies = catalogService.listMovies();
        if (movies.isEmpty()) {
            out.println("No movies in the catalog.");
            return;
        }
        out.println("Movies:");
        for (Movie movie : movies) {
            int available = catalogService.listAvailableCopies(movie.id()).size();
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
        MovieDetail detail = catalogService.getMovieDetail(movieId);
        Movie movie = detail.movie();
        out.printf("#%d %s (%s, %s min)%n",
                movie.id(),
                movie.title(),
                movie.releaseYear() == null ? "?" : movie.releaseYear(),
                movie.durationMinutes() == null ? "?" : movie.durationMinutes());
        out.println("  Genres: " + joinGenres(detail.genres()));
        out.println("  Actors: " + joinActors(detail.actors()));
        List<MovieCopy> copies = catalogService.listCopies(movieId);
        if (copies.isEmpty()) {
            out.println("  No copies.");
            return;
        }
        out.println("  Copies:");
        for (MovieCopy copy : copies) {
            boolean available = catalogService.isCopyAvailable(copy.id());
            out.printf("    #%d %s at %s, %s (%s)%n",
                    copy.id(),
                    copy.format().dbValue(),
                    copy.branch().name(),
                    copy.condition().dbValue(),
                    available ? "available" : "not available");
        }
    }

    private void listCustomers() {
        List<Customer> customerList = customerService.listCustomers(currentUser);
        if (customerList.isEmpty()) {
            out.println("No customers.");
            return;
        }
        out.println("Customers:");
        for (Customer customer : customerList) {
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
        Customer saved = customerService.registerCustomer(currentUser,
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

    private void rentForCustomer() {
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
        Rental rental = rentalService.rent(currentUser, customerId, employeeId, copyIds);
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
        showRentals(rentalService.listActiveRentals(currentUser), "Active rentals");
        Integer itemId = readInt("Rental item id to return: ");
        if (itemId == null) {
            return;
        }
        RentalItem returned = rentalService.returnItem(currentUser, itemId);
        out.println("Item #" + returned.id() + " returned on " + returned.returnDate() + ".");
    }

    private void cancelRental() {
        showRentals(rentalService.listActiveRentals(currentUser), "Active rentals");
        Integer rentalId = readInt("Rental id to cancel: ");
        if (rentalId == null) {
            return;
        }
        rentalService.cancelRental(currentUser, rentalId);
        out.println("Rental #" + rentalId + " cancelled; its open copies are free again.");
    }

    private void customerHistory() {
        Integer customerId = readInt("Customer id: ");
        if (customerId == null) {
            return;
        }
        Customer customer = customerService.getCustomer(currentUser, customerId);
        showRentals(rentalService.rentalHistory(currentUser, customerId),
                "Rentals of " + customer.firstName() + " " + customer.lastName());
    }

    private void myHistory() {
        if (currentUser.customerId() == null) {
            out.println("This account is not linked to a customer; ask an admin.");
            return;
        }
        int customerId = currentUser.customerId();
        Customer customer = customerService.getCustomer(currentUser, customerId);
        showRentals(rentalService.rentalHistory(currentUser, customerId),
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
        List<Employee> employees = rentalService.listEmployees();
        out.println("Employees:");
        for (Employee employee : employees) {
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
        for (Movie movie : catalogService.listMovies()) {
            for (MovieCopy copy : catalogService.listCopies(movie.id())) {
                any = true;
                out.printf("  #%d %s [%s, %s], %s (%s)%n",
                        copy.id(),
                        copy.movie().title(),
                        copy.format().dbValue(),
                        copy.branch().name(),
                        copy.condition().dbValue(),
                        catalogService.isCopyAvailable(copy.id())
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
