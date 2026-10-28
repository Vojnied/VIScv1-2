package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.ICustomerDao;
import cz.vsb.fei.jat.objects.Customer;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final ICustomerDao customerDao;
    private final CustomerEntityMapper mapper;

    @Override
    public Customer createCustomer(Customer customer) {
        int id = customerDao.createCustomer(mapper.toEntity(customer));
        return new Customer(id, customer.getFname(), customer.getLname(),
                customer.getPhone(), customer.getEmail(), new ArrayList<>());
    }

    @Override
    public Customer getCustomer(int customerId) {
        return customerDao.getCustomer(customerId);
    }
}
