package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Customer;
import cz.vsb.fei.jat.service.CustomerService;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerViewMapper mapper;

    public CustomerViewModel createCustomer(Customer customer) {
        return mapper.toView(customerService.createCustomer(customer));
    }

    public CustomerViewModel getCustomer(int customerId) {
        Customer customer = customerService.getCustomer(customerId);
        return customer == null ? null : mapper.toView(customer);
    }
}
