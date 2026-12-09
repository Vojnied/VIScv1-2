package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.AccessDeniedException;
import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.PriceList;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.RentalStatus;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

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

    /**
     * The employee an administrator account works as, if it is linked to one.
     */
    public java.util.Optional<Employee> employeeOf(User actor) {
        if (actor == null || actor.employeeId() == null) {
            return java.util.Optional.empty();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            java.util.Optional<Employee> employee = unit.employees().findById(actor.employeeId());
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

    /**
     * Today's date as the services see it (the injected clock), so the UI
     * computes overdue items against the same date as the business rules.
     */
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /**
     * Creates an active rental: validation reads, the header row insert and
     * the individual item inserts all share one unit of work, so on the SQL
     * backend the whole use case is one atomic transaction.
     */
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

    /**
     * Self-service rental: the customer only picks the branch where the copies
     * are picked up. The rental is processed by an employee of that branch
     * (the one with the lowest id) and every copy must be stored there.
     */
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
                                List<Integer> copyIds, boolean copiesFromEmployeeBranch) {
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
            if (copiesFromEmployeeBranch && copy.branch().id() != employee.branch().id()) {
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

    /**
     * Marks one item as returned. The rental is completed once every item of
     * the rental has a return date.
     */
    public RentalItem returnItem(User actor, int rentalItemId) {
        return returnItem(actor, rentalItemId, false);
    }

    /**
     * Marks one item as returned; with {@code damaged} the returned copy is
     * also marked Damaged so it cannot be rented again until it is repaired
     * (only staff, i.e. an administrator, can record damage).
     */
    public RentalItem returnItem(User actor, int rentalItemId, boolean damaged) {
        if (damaged) {
            Authorization.requireAdmin(actor, "record a damaged copy");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            Rental rental = null;
            RentalItem target = null;
            for (Rental candidate : unit.rentals().findAll()) {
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
            Authorization.requireSelfOrAdmin(actor, rental.customer().id(),
                    "You can only return items of your own rentals");
            if (target.isReturned()) {
                throw new BusinessRuleException("Rental item " + rentalItemId + " is already returned");
            }
            if (rental.status() != RentalStatus.ACTIVE) {
                throw new BusinessRuleException("Only items of active rentals can be returned");
            }
            LocalDate returnDate = LocalDate.now(clock);
            unit.rentals().markItemReturned(rentalItemId, returnDate);
            if (damaged) {
                MovieCopy copy = target.copy();
                unit.copies().update(new MovieCopy(copy.id(), copy.movie(), copy.branch(),
                        copy.format(), CopyCondition.DAMAGED));
            }
            boolean allReturned = rental.items().stream()
                    .allMatch(item -> item.id() == rentalItemId || item.isReturned());
            if (allReturned) {
                unit.rentals().updateStatus(rental.id(), RentalStatus.COMPLETED);
            }
            unit.commit();
            return target.withReturnDate(returnDate);
        }
    }

    /**
     * Cancels an active rental: open item rows are deleted so the copies become
     * rentable again, and the rental is marked Cancelled. Already returned rows
     * (if any) stay for history.
     */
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
