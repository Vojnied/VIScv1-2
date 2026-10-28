package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Customer;

public class CustomerViewMapper {

    public CustomerViewModel toView(Customer c) {
        return new CustomerViewModel(c.getId(), c.getFname(), c.getLname(),
                c.getPhone(), c.getEmail());
    }
}
