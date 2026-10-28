package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.objects.Item;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {

    private final IItemDao itemDao;
    private final ItemEntityMapper mapper;

    @Override
    public List<Item> getAllItems() {
        return mapper.toDomain(itemDao.getAllItems());
    }

    @Override
    public Item createItem(Item item) {
        int id = itemDao.createItem(mapper.toEntity(item));
        return new Item(id, item.getName(), item.getDescription(), item.getPrice(), item.getShoppingCartId());
    }
}
