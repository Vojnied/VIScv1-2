package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.objects.ShoppingCart;

public interface ShoppingCartService {
    ShoppingCart createShoppingCart(ShoppingCart shoppingCart);
    ShoppingCart getShoppingCart(int shoppingCartId);
}
