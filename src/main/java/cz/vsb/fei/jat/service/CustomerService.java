package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.objects.Customer;

public interface CustomerService {
    Customer createCustomer(Customer customer);
    Customer getCustomer(int customerId);
}
