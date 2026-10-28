package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.IOrderDao;
import cz.vsb.fei.jat.objects.Order;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final IOrderDao orderDao;
    private final OrderEntityMapper mapper;

    @Override
    public Order createOrder(Order order) {
        int id = orderDao.createOrder(mapper.toEntity(order));
        return new Order(id, order.getShoppingCart(), order.getCustomer(), order.getAddress());
    }

    @Override
    public Order getOrder(int orderId) {
        return orderDao.getOrder(orderId);
    }
}
