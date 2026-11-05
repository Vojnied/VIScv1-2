package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.PriceList;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.repository.CustomerRepository;
import cz.vsb.fei.jat.repository.EmployeeRepository;
import cz.vsb.fei.jat.repository.MovieCopyRepository;
import cz.vsb.fei.jat.repository.RentalRepository;
import cz.vsb.fei.jat.repository.TransactionManager;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class RentalService {

    private static final int RENTAL_DAYS = 7;

    private final RentalRepository rentals;
    private final CustomerRepository customers;
    private final EmployeeRepository employees;
    private final MovieCopyRepository copies;
    private final TransactionManager transactions;
    private final Clock clock;

    public RentalService(RentalRepository rentals, CustomerRepository customers,
                         EmployeeRepository employees, MovieCopyRepository copies,
                         TransactionManager transactions) {
        this(rentals, customers, employees, copies, transactions, Clock.systemDefaultZone());
    }

    public RentalService(RentalRepository rentals, CustomerRepository customers,
                         EmployeeRepository employees, MovieCopyRepository copies,
                         TransactionManager transactions, Clock clock) {
        this.rentals = rentals;
        this.customers = customers;
        this.employees = employees;
        this.copies = copies;
        this.transactions = transactions;
        this.clock = clock;
    }

    public List<Employee> listEmployees() {
        return employees.findAll();
    }

    public List<Rental> listActiveRentals() {
        return rentals.findActive();
    }

    public Rental getRental(int rentalId) {
        return rentals.findById(rentalId)
                .orElseThrow(() -> new NotFoundException(
                        "Rental " + rentalId + " does not exist"));
    }

    public List<Rental> rentalHistory(int customerId) {
        if (customers.findById(customerId).isEmpty()) {
            throw new NotFoundException("Customer " + customerId + " does not exist");
        }
        return rentals.findByCustomer(customerId);
    }

    /**
     * Creates an active rental with one item per copy. All checks and the
     * insert run in one transaction so concurrent rentals cannot slip through
     * on the SQL backend.
     */
    public Rental rent(int customerId, int employeeId, List<Integer> copyIds) {
        return transactions.inTransaction(() -> {
            Customer customer = customers.findById(customerId)
                    .orElseThrow(() -> new NotFoundException(
                            "Customer " + customerId + " does not exist"));
            Employee employee = employees.findById(employeeId)
                    .orElseThrow(() -> new NotFoundException(
                            "Employee " + employeeId + " does not exist"));
            if (copyIds == null || copyIds.isEmpty()) {
                throw new BusinessRuleException("At least one copy must be selected");
            }
            if (new HashSet<>(copyIds).size() != copyIds.size()) {
                throw new BusinessRuleException("The same copy cannot be rented twice");
            }
            LocalDate today = LocalDate.now(clock);
            List<RentalItem> items = new ArrayList<>();
            for (Integer copyId : copyIds) {
                MovieCopy copy = copies.findById(copyId)
                        .orElseThrow(() -> new NotFoundException(
                                "Copy " + copyId + " does not exist"));
                if (copy.condition() != CopyCondition.GOOD) {
                    throw new BusinessRuleException("Copy " + copyId + " is "
                            + copy.condition().dbValue() + " and cannot be rented");
                }
                if (!copies.isAvailable(copyId)) {
                    throw new BusinessRuleException("Copy " + copyId + " is already rented");
                }
                items.add(new RentalItem(0, copy, today.plusDays(RENTAL_DAYS), null,
                        PriceList.priceFor(copy.format())));
            }
            Rental rental = new Rental(0, customer, employee, employee.branch(), today,
                    RentalStatus.ACTIVE, items);
            return rentals.insert(rental);
        });
    }

    /**
     * Marks one item as returned. The rental is completed once every item of
     * the rental has a return date.
     */
    public RentalItem returnItem(int rentalItemId) {
        Rental rental = null;
        RentalItem target = null;
        for (Rental candidate : rentals.findAll()) {
            for (RentalItem item : candidate.items()) {
                if (item.id() == rentalItemId) {
                    rental = candidate;
                    target = item;
                }
            }
        }
        if (target == null) {
            throw new NotFoundException("Rental item " + rentalItemId + " does not exist");
        }
        if (target.isReturned()) {
            throw new BusinessRuleException("Rental item " + rentalItemId + " is already returned");
        }
        if (rental.status() != RentalStatus.ACTIVE) {
            throw new BusinessRuleException("Only items of active rentals can be returned");
        }
        RentalItem returnedItem = target;
        Rental activeRental = rental;
        return transactions.inTransaction(() -> {
            LocalDate returnDate = LocalDate.now(clock);
            rentals.markItemReturned(rentalItemId, returnDate);
            boolean allReturned = activeRental.items().stream()
                    .allMatch(item -> item.id() == rentalItemId || item.isReturned());
            if (allReturned) {
                rentals.updateStatus(activeRental.id(), RentalStatus.COMPLETED);
            }
            return returnedItem.withReturnDate(returnDate);
        });
    }

    /**
     * Cancels an active rental: open item rows are deleted so the copies become
     * rentable again, and the rental is marked Cancelled. Already returned rows
     * (if any) stay for history.
     */
    public void cancelRental(int rentalId) {
        Rental rental = getRental(rentalId);
        if (rental.status() != RentalStatus.ACTIVE) {
            throw new BusinessRuleException("Only an active rental can be cancelled");
        }
        transactions.inTransaction(() -> {
            rentals.deleteOpenItems(rentalId);
            rentals.updateStatus(rentalId, RentalStatus.CANCELLED);
        });
    }
}
