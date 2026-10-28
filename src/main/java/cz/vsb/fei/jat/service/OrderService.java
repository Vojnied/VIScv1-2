package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.objects.Order;

public interface OrderService {
    Order createOrder(Order order);
    Order getOrder(int orderId);
}
