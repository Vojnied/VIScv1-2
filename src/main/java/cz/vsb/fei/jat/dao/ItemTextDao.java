package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.objects.Item;

import java.sql.SQLException;
import java.util.List;

public class ItemTextDao implements IItemDao{

    @Override
    public List<Item> getAllItems() throws SQLException {
        return List.of();
    }

    @Override
    public void createItem(Item item) throws SQLException {

    }
}
