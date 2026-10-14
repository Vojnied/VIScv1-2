package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.database.SQLConnection;
import cz.vsb.fei.jat.objects.Item;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ItemSQLDao implements IItemDao {

    private final SQLConnection connection;

    public ItemSQLDao(SQLConnection connection) {
        this.connection = connection;
    }

    @Override
    public List<Item> getAllItems() throws SQLException {
        return new ArrayList<>();
    }

    @Override
    public void createItem(Item item) throws SQLException {
        return;
        }
}

