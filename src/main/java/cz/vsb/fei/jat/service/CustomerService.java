package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.util.List;

public class CustomerService {

    private final UnitOfWorkFactory factory;

    public CustomerService(UnitOfWorkFactory factory) {
        this.factory = factory;
    }

    public List<Customer> listCustomers(User actor) {
        Authorization.requireAdmin(actor, "list customers");
        try (UnitOfWork unit = factory.createUnit()) {
            List<Customer> customers = unit.customers().findAll();
            unit.commit();
            return customers;
        }
    }

    public Customer getCustomer(User actor, int customerId) {
        Authorization.requireSelfOrAdmin(actor, customerId,
                "You can only view your own customer profile");
        try (UnitOfWork unit = factory.createUnit()) {
            Customer customer = unit.customers().findById(customerId)
                    .orElseThrow(() -> new NotFoundException(
                            "Customer " + customerId + " does not exist"));
            unit.commit();
            return customer;
        }
    }

    public Customer registerCustomer(User actor, Customer customer) {
        Authorization.requireAdmin(actor, "register customers");
        validate(customer);
        try (UnitOfWork unit = factory.createUnit()) {
            Customer saved = unit.customers().insert(customer);
            unit.commit();
            return saved;
        }
    }

    /**
     * Updates name and phone. A customer may edit their own profile, an
     * administrator any customer.
     */
    public Customer updateCustomer(User actor, Customer customer) {
        Authorization.requireSelfOrAdmin(actor, customer.id(),
                "You can only edit your own profile");
        validate(customer);
        try (UnitOfWork unit = factory.createUnit()) {
            if (unit.customers().findById(customer.id()).isEmpty()) {
                throw new NotFoundException("Customer " + customer.id() + " does not exist");
            }
            unit.customers().update(customer);
            unit.commit();
            return customer;
        }
    }

    private static void validate(Customer customer) {
        if (customer.firstName() == null || customer.firstName().isBlank()) {
            throw new BusinessRuleException("First name must not be blank");
        }
        if (customer.lastName() == null || customer.lastName().isBlank()) {
            throw new BusinessRuleException("Last name must not be blank");
        }
        if (customer.phone() != null && customer.phone().isBlank()) {
            throw new BusinessRuleException("Phone must be empty or a real number");
        }
    }
}
