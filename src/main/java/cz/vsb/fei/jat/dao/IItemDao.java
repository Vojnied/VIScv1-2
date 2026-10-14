package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.ItemEntity;
import java.util.List;

public interface IItemDao {
    List<ItemEntity> getAllItems();
    void createItem(ItemEntity item);
}
