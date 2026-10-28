package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.OrderEntity;
import cz.vsb.fei.jat.objects.Order;

public interface IOrderDao {
    int createOrder(OrderEntity order);
    Order getOrder(int orderId);
}
