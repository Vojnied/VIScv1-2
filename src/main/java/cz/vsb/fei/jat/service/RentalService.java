package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.PriceList;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.AccessDeniedException;
import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

//Creating, returning and cancelling rentals
public class RentalService {

    private static final int RENTAL_DAYS = 7;

    private final UnitOfWorkFactory factory;
    private final Clock clock;

    public RentalService(UnitOfWorkFactory factory) {
        this(factory, Clock.systemDefaultZone());
    }

    public RentalService(UnitOfWorkFactory factory, Clock clock) {
        this.factory = factory;
        this.clock = clock;
    }

    public List<Employee> listEmployees() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Employee> employees = unit.employees().findAll();
            unit.commit();
            return employees;
        }
    }

    public List<Rental> listActiveRentals(User actor) {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Rental> rentals;
            if (actor == null) {
                throw new AccessDeniedException("Sign in to see rentals");
            }
            if (actor.isAdmin()) {
                rentals = unit.rentals().findActive();
            } else {
                if (actor.customerId() == null) {
                    throw new AccessDeniedException(
                            "This account is not linked to a customer");
                }
                rentals = unit.rentals().findActiveByCustomer(actor.customerId());
            }
            unit.commit();
            return rentals;
        }
    }

    public Rental getRental(User actor, int rentalId) {
        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = unit.rentals().findById(rentalId)
                    .orElseThrow(() -> new NotFoundException(
                            "Rental " + rentalId + " does not exist"));
            Authorization.requireSelfOrAdmin(actor, rental.customer().id(),
                    "You can only view your own rentals");
            unit.commit();
            return rental;
        }
    }

    public List<Rental> rentalHistory(User actor, int customerId) {
        Authorization.requireSelfOrAdmin(actor, customerId,
                "You can only view your own rental history");
        try (UnitOfWork unit = factory.createUnit()) {
            if (unit.customers().findById(customerId).isEmpty()) {
                throw new NotFoundException("Customer " + customerId + " does not exist");
            }
            List<Rental> rentals = unit.rentals().findByCustomer(customerId);
            unit.commit();
            return rentals;
        }
    }

    //Employee linked to the account, if any
    public Optional<Employee> employeeOf(User actor) {
        if (actor == null || actor.employeeId() == null) {
            return Optional.empty();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            Optional<Employee> employee = unit.employees().findById(actor.employeeId());
            unit.commit();
            return employee;
        }
    }

    public List<RentalBranch> listBranches() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<RentalBranch> branches = unit.branches().findAll();
            unit.commit();
            return branches;
        }
    }

    //Current date of the service clock
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    //Rental created by an administrator for any customer
    public Rental rent(User actor, int customerId, int employeeId, List<Integer> copyIds) {
        Authorization.requireSelfOrAdmin(actor, customerId,
                "You can only rent copies for yourself");
        if (actor.employeeId() != null && actor.employeeId() != employeeId) {
            throw new AccessDeniedException(
                    "Your account processes rentals as employee " + actor.employeeId());
        }
        try (UnitOfWork unit = factory.createUnit()) {
            Customer customer = findCustomer(unit, customerId);
            Employee employee = unit.employees().findById(employeeId)
                    .orElseThrow(() -> new NotFoundException(
                            "Employee " + employeeId + " does not exist"));
            Rental saved = createRental(unit, customer, employee, copyIds, false);
            unit.commit();
            return saved;
        }
    }

    //Rental created by a customer at a chosen branch
    public Rental rentAtBranch(User actor, int customerId, int branchId, List<Integer> copyIds) {
        Authorization.requireSelfOrAdmin(actor, customerId,
                "You can only rent copies for yourself");
        try (UnitOfWork unit = factory.createUnit()) {
            Customer customer = findCustomer(unit, customerId);
            RentalBranch branch = unit.branches().findById(branchId)
                    .orElseThrow(() -> new NotFoundException(
                            "Branch " + branchId + " does not exist"));
            Employee employee = unit.employees().findByBranch(branchId).stream()
                    .min(Comparator.comparingInt(Employee::id))
                    .orElseThrow(() -> new BusinessRuleException(
                            "Branch " + branch.name() + " has no staff to process rentals"));
            Rental saved = createRental(unit, customer, employee, copyIds, true);
            unit.commit();
            return saved;
        }
    }

    private static Customer findCustomer(UnitOfWork unit, int customerId) {
        return unit.customers().findById(customerId)
                .orElseThrow(() -> new NotFoundException(
                        "Customer " + customerId + " does not exist"));
    }

    private Rental createRental(UnitOfWork unit, Customer customer, Employee employee,
                                List<Integer> copyIds, boolean copiesMustBeAtBranch) {
        if (copyIds == null || copyIds.isEmpty()) {
            throw new BusinessRuleException("At least one copy must be selected");
        }
        if (new HashSet<>(copyIds).size() != copyIds.size()) {
            throw new BusinessRuleException("The same copy cannot be rented twice");
        }
        LocalDate today = LocalDate.now(clock);
        List<RentalItem> items = new ArrayList<>();
        for (Integer copyId : copyIds) {
            MovieCopy copy = unit.copies().findById(copyId)
                    .orElseThrow(() -> new NotFoundException(
                            "Copy " + copyId + " does not exist"));
            if (copy.condition() != CopyCondition.GOOD) {
                throw new BusinessRuleException("Copy " + copyId + " is "
                        + copy.condition().dbValue() + " and cannot be rented");
            }
            if (!unit.copies().isAvailable(copyId)) {
                throw new BusinessRuleException("Copy " + copyId + " is already rented");
            }
            if (copiesMustBeAtBranch && copy.branch().id() != employee.branch().id()) {
                throw new BusinessRuleException("Copy " + copyId + " is stored in "
                        + copy.branch().name() + ", not in " + employee.branch().name());
            }
            items.add(new RentalItem(0, copy, today.plusDays(RENTAL_DAYS), null,
                    PriceList.priceFor(copy.format())));
        }
        Rental header = new Rental(0, customer, employee, employee.branch(), today,
                RentalStatus.ACTIVE, List.of());
        Rental savedHeader = unit.rentals().insert(header);
        List<RentalItem> savedItems = new ArrayList<>();
        for (RentalItem item : items) {
            savedItems.add(unit.rentalItems().insert(savedHeader.id(), item));
        }
        return new Rental(savedHeader.id(), customer, employee,
                employee.branch(), today, RentalStatus.ACTIVE, savedItems);
    }

    public RentalItem returnItem(User actor, int rentalItemId) {
        return returnItem(actor, rentalItemId, false);
    }

    //Returns one item and optionally marks its copy Damaged
    public RentalItem returnItem(User actor, int rentalItemId, boolean damaged) {
        if (damaged) {
            Authorization.requireAdmin(actor, "record a damaged copy");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = null;
            RentalItem returnedItem = null;
            for (Rental candidate : unit.rentals().findAll()) {
                for (RentalItem item : candidate.items()) {
                    if (item.id() == rentalItemId) {
                        rental = candidate;
                        returnedItem = item;
                    }
                }
            }
            if (returnedItem == null) {
                throw new NotFoundException("Rental item " + rentalItemId + " does not exist");
            }
            Authorization.requireSelfOrAdmin(actor, rental.customer().id(),
                    "You can only return items of your own rentals");
            if (returnedItem.isReturned()) {
                throw new BusinessRuleException("Rental item " + rentalItemId + " is already returned");
            }
            if (rental.status() != RentalStatus.ACTIVE) {
                throw new BusinessRuleException("Only items of active rentals can be returned");
            }
            LocalDate returnDate = LocalDate.now(clock);
            unit.rentals().markItemReturned(rentalItemId, returnDate);
            if (damaged) {
                MovieCopy copy = returnedItem.copy();
                unit.copies().update(new MovieCopy(copy.id(), copy.movie(), copy.branch(),
                        copy.format(), CopyCondition.DAMAGED));
            }
            boolean allReturned = rental.items().stream()
                    .allMatch(item -> item.id() == rentalItemId || item.isReturned());
            if (allReturned) {
                unit.rentals().updateStatus(rental.id(), RentalStatus.COMPLETED);
            }
            unit.commit();
            return returnedItem.withReturnDate(returnDate);
        }
    }

    //Cancels an active rental and releases its copies
    public void cancelRental(User actor, int rentalId) {
        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = unit.rentals().findById(rentalId)
                    .orElseThrow(() -> new NotFoundException(
                            "Rental " + rentalId + " does not exist"));
            Authorization.requireSelfOrAdmin(actor, rental.customer().id(),
                    "You can only cancel your own rentals");
            if (rental.status() != RentalStatus.ACTIVE) {
                throw new BusinessRuleException("Only an active rental can be cancelled");
            }
            unit.rentals().deleteOpenItems(rentalId);
            unit.rentals().updateStatus(rentalId, RentalStatus.CANCELLED);
            unit.commit();
        }
    }
}
