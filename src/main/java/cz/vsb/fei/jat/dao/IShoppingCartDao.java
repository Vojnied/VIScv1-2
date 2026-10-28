package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.ShoppingCartEntity;
import cz.vsb.fei.jat.objects.ShoppingCart;

public interface IShoppingCartDao {
    int createShoppingCart(ShoppingCartEntity shoppingCart);
    ShoppingCart getShoppingCart(int shoppingCartId);
}
