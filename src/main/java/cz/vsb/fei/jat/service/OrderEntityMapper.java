package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.entities.OrderEntity;
import cz.vsb.fei.jat.objects.Order;

public class OrderEntityMapper {

    public OrderEntity toEntity(Order o) {
        return new OrderEntity(o.getId(), o.getShoppingCart().getId(),
                o.getCustomer().getId(), o.getAddress().getId());
    }
}
