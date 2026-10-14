package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.objects.Item;

import java.sql.SQLException;
import java.util.List;

public interface IItemDao {

    List<Item> getAllItems() throws SQLException;

    void createItem(Item item) throws SQLException;
}
