package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.ShoppingCart;

public class ShoppingCartViewMapper {

    public ShoppingCartViewModel toView(ShoppingCart c) {
        return new ShoppingCartViewModel(c.getId(), c.getCurrentPrice());
    }
}
