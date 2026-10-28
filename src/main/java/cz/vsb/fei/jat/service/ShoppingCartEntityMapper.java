package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.entities.ShoppingCartEntity;
import cz.vsb.fei.jat.objects.ShoppingCart;
import java.util.ArrayList;

public class ShoppingCartEntityMapper {

    public ShoppingCart toDomain(ShoppingCartEntity e) {
        return new ShoppingCart(e.getId(), e.getCurrentPrice(), new ArrayList<>(), new ArrayList<>());
    }

    public ShoppingCartEntity toEntity(ShoppingCart c) {
        return new ShoppingCartEntity(c.getId(), c.getCurrentPrice());
    }
}
