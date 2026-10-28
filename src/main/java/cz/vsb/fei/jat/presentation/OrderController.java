package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Order;
import cz.vsb.fei.jat.service.OrderService;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderViewMapper mapper;

    public OrderViewModel createOrder(Order order) {
        return mapper.toView(orderService.createOrder(order));
    }

    public OrderViewModel getOrder(int orderId) {
        Order order = orderService.getOrder(orderId);
        return order == null ? null : mapper.toView(order);
    }
}
