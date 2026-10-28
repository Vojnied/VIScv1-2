package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.entities.ItemEntity;
import cz.vsb.fei.jat.objects.Item;
import java.util.List;
import java.util.stream.Collectors;

public class ItemEntityMapper {

    public Item toDomain(ItemEntity e) {
        return new Item(e.getId(), e.getName(), e.getDescription(), e.getPrice(), e.getShoppingCartId());
    }

    public List<Item> toDomain(List<ItemEntity> list) {
        return list.stream().map(this::toDomain).collect(Collectors.toList());
    }

    public ItemEntity toEntity(Item i) {
        return new ItemEntity(i.getId(), i.getName(), i.getDescription(), i.getPrice(), i.getShoppingCartId());
    }
}
