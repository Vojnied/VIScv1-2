package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Customer;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository {

    Optional<Customer> findById(int id);

    List<Customer> findAll();

    Customer insert(Customer customer);

    void update(Customer customer);
}
