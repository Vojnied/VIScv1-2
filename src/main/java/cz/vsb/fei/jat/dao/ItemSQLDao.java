package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.ItemEntity;
import cz.vsb.fei.jat.database.SQLConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ItemSQLDao implements IItemDao {

    private final SQLConnection connection;

    @Override
    public List<ItemEntity> getAllItems() {
        String sql = "SELECT id, name, description, price FROM Item";
        List<ItemEntity> result = new ArrayList<>();
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ItemEntity(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getBigDecimal("price")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load items", e);
        }
        return result;
    }

    @Override
    public void createItem(ItemEntity item) {
    }
}
