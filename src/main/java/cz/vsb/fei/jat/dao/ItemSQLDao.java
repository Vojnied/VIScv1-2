package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.ItemEntity;
import cz.vsb.fei.jat.database.SQLConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ItemSQLDao implements IItemDao {

    private final SQLConnection connection;

    @Override
    public List<ItemEntity> getAllItems() {
        String sql = "SELECT id, name, description, price, shopping_cart_id FROM Item";
        List<ItemEntity> result = new ArrayList<>();
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ItemEntity(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getBigDecimal("price"),
                        rs.getInt("shopping_cart_id")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load items", e);
        }
        return result;
    }

    @Override
    public int createItem(ItemEntity item) {
        String sql = "INSERT INTO Item (name, description, price, shopping_cart_id) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.getName());
            ps.setString(2, item.getDescription());
            ps.setBigDecimal(3, item.getPrice());
            ps.setInt(4, item.getShoppingCartId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Creating item did not return a generated id");
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create item", e);
        }
    }
}
