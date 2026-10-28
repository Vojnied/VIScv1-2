package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.ShoppingCart;
import cz.vsb.fei.jat.service.ShoppingCartService;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ShoppingCartController {

    private final ShoppingCartService shoppingCartService;
    private final ShoppingCartViewMapper mapper;

    public ShoppingCartViewModel createShoppingCart(ShoppingCart shoppingCart) {
        return mapper.toView(shoppingCartService.createShoppingCart(shoppingCart));
    }

    public ShoppingCartViewModel getShoppingCart(int shoppingCartId) {
        ShoppingCart shoppingCart = shoppingCartService.getShoppingCart(shoppingCartId);
        return shoppingCart == null ? null : mapper.toView(shoppingCart);
    }
}
