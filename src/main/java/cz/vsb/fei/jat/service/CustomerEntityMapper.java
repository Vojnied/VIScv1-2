package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.entities.CustomerEntity;
import cz.vsb.fei.jat.objects.Customer;
import java.util.ArrayList;

public class CustomerEntityMapper {

    public Customer toDomain(CustomerEntity e) {
        return new Customer(e.getId(), e.getFname(), e.getLname(), e.getPhone(), e.getEmail(), new ArrayList<>());
    }

    public CustomerEntity toEntity(Customer c) {
        return new CustomerEntity(c.getId(), c.getFname(), c.getLname(), c.getPhone(), c.getEmail());
    }
}
