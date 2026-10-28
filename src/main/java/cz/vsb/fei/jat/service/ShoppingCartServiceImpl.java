package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.IShoppingCartDao;
import cz.vsb.fei.jat.objects.ShoppingCart;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ShoppingCartServiceImpl implements ShoppingCartService {

    private final IShoppingCartDao shoppingCartDao;
    private final ShoppingCartEntityMapper mapper;

    @Override
    public ShoppingCart createShoppingCart(ShoppingCart shoppingCart) {
        int id = shoppingCartDao.createShoppingCart(mapper.toEntity(shoppingCart));
        return new ShoppingCart(id, shoppingCart.getCurrentPrice(), new ArrayList<>(), new ArrayList<>());
    }

    @Override
    public ShoppingCart getShoppingCart(int shoppingCartId) {
        return shoppingCartDao.getShoppingCart(shoppingCartId);
    }
}
