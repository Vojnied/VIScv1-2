package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.CustomerEntity;
import cz.vsb.fei.jat.objects.Customer;

public interface ICustomerDao {
    int createCustomer(CustomerEntity customer);
    Customer getCustomer(int customerId);
}
