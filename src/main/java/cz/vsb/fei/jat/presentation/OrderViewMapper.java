package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Order;
import java.util.List;
import java.util.stream.Collectors;

public class OrderViewMapper {

    private final ItemViewMapper itemViewMapper = new ItemViewMapper();
    private final CustomerViewMapper customerViewMapper = new CustomerViewMapper();
    private final AddressViewMapper addressViewMapper = new AddressViewMapper();
    private final ShoppingCartViewMapper shoppingCartViewMapper = new ShoppingCartViewMapper();

    public OrderViewModel toView(Order o) {
        List<ItemViewModel> items = o.getShoppingCart().getItems().stream()
                .map(itemViewMapper::toView)
                .collect(Collectors.toList());
        return new OrderViewModel(
                o.getId(),
                customerViewMapper.toView(o.getCustomer()),
                addressViewMapper.toView(o.getAddress()),
                shoppingCartViewMapper.toView(o.getShoppingCart()),
                items);
    }
}
