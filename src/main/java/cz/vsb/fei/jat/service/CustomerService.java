package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.repository.CustomerRepository;

import java.util.List;

public class CustomerService {

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    public List<Customer> listCustomers() {
        return customers.findAll();
    }

    public Customer getCustomer(int customerId) {
        return customers.findById(customerId)
                .orElseThrow(() -> new NotFoundException(
                        "Customer " + customerId + " does not exist"));
    }

    public Customer registerCustomer(Customer customer) {
        if (customer.firstName() == null || customer.firstName().isBlank()) {
            throw new BusinessRuleException("First name must not be blank");
        }
        if (customer.lastName() == null || customer.lastName().isBlank()) {
            throw new BusinessRuleException("Last name must not be blank");
        }
        if (customer.phone() != null && customer.phone().isBlank()) {
            throw new BusinessRuleException("Phone must be empty or a real number");
        }
        return customers.insert(customer);
    }
}
