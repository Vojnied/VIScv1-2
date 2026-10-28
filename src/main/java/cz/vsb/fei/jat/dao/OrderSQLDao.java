package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.OrderEntity;
import cz.vsb.fei.jat.database.SQLConnection;
import cz.vsb.fei.jat.objects.Address;
import cz.vsb.fei.jat.objects.Customer;
import cz.vsb.fei.jat.objects.Item;
import cz.vsb.fei.jat.objects.Order;
import cz.vsb.fei.jat.objects.ShoppingCart;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderSQLDao implements IOrderDao {

    private final SQLConnection connection;

    @Override
    public int createOrder(OrderEntity order) {
        String sql = "INSERT INTO [Order] (shopping_cart_id, customer_id, address_id) "
                + "VALUES (?, ?, ?)";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, order.getShoppingCartId());
            ps.setInt(2, order.getCustomerId());
            ps.setInt(3, order.getAddressId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Creating order did not return a generated id");
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create order", e);
        }
    }

    @Override
    public Order getOrder(int orderId) {
        String sql = "SELECT o.id AS order_id, "
                + "c.id AS customer_id, c.fname, c.lname, c.phone, c.email, "
                + "a.id AS address_id, a.street, a.city, a.HouseNumber, a.zipcode, "
                + "sc.id AS cart_id, sc.current_price, "
                + "i.id AS item_id, i.name AS item_name, i.description AS item_description, "
                + "i.price AS item_price, i.shopping_cart_id AS item_cart_id "
                + "FROM [Order] o "
                + "JOIN Customer c ON c.id = o.customer_id "
                + "JOIN Address a ON a.id = o.address_id "
                + "JOIN ShoppingCart sc ON sc.id = o.shopping_cart_id "
                + "LEFT JOIN Item i ON i.shopping_cart_id = sc.id "
                + "WHERE o.id = ? "
                + "ORDER BY i.id";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int id = rs.getInt("order_id");
                Customer customer = new Customer(rs.getInt("customer_id"), rs.getString("fname"),
                        rs.getString("lname"), rs.getString("phone"), rs.getString("email"),
                        new ArrayList<>());
                Address address = new Address(rs.getInt("address_id"), rs.getString("street"),
                        rs.getString("city"), rs.getString("HouseNumber"), rs.getString("zipcode"),
                        new ArrayList<>());
                ArrayList<Item> items = new ArrayList<>();
                ShoppingCart shoppingCart = new ShoppingCart(rs.getInt("cart_id"),
                        rs.getBigDecimal("current_price"), items, new ArrayList<>());
                do {
                    int itemId = rs.getInt("item_id");
                    if (!rs.wasNull()) {
                        items.add(new Item(itemId, rs.getString("item_name"),
                                rs.getString("item_description"), rs.getBigDecimal("item_price"),
                                rs.getInt("item_cart_id")));
                    }
                } while (rs.next());
                return new Order(id, shoppingCart, customer, address);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load order " + orderId, e);
        }
    }
}
