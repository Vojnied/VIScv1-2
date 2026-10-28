package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.ShoppingCartEntity;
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
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ShoppingCartSQLDao implements IShoppingCartDao {

    private final SQLConnection connection;

    @Override
    public int createShoppingCart(ShoppingCartEntity shoppingCart) {
        String sql = "INSERT INTO ShoppingCart (current_price) VALUES (?)";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, shoppingCart.getCurrentPrice());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Creating shopping cart did not return a generated id");
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create shopping cart", e);
        }
    }

    @Override
    public ShoppingCart getShoppingCart(int shoppingCartId) {
        String sql = "SELECT sc.id AS cart_id, sc.current_price, "
                + "i.id AS item_id, i.name AS item_name, i.description AS item_description, "
                + "i.price AS item_price, i.shopping_cart_id AS item_cart_id, "
                + "o.id AS order_id, "
                + "c.id AS customer_id, c.fname, c.lname, c.phone, c.email, "
                + "a.id AS address_id, a.street, a.city, a.HouseNumber, a.zipcode "
                + "FROM ShoppingCart sc "
                + "LEFT JOIN Item i ON i.shopping_cart_id = sc.id "
                + "LEFT JOIN [Order] o ON o.shopping_cart_id = sc.id "
                + "LEFT JOIN Customer c ON c.id = o.customer_id "
                + "LEFT JOIN Address a ON a.id = o.address_id "
                + "WHERE sc.id = ? "
                + "ORDER BY o.id, i.id";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, shoppingCartId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                ShoppingCart shoppingCart = new ShoppingCart(rs.getInt("cart_id"),
                        rs.getBigDecimal("current_price"), new ArrayList<>(), new ArrayList<>());
                Map<Integer, Item> items = new LinkedHashMap<>();
                Map<Integer, Order> orders = new LinkedHashMap<>();
                do {
                    int itemId = rs.getInt("item_id");
                    if (!rs.wasNull() && !items.containsKey(itemId)) {
                        items.put(itemId, new Item(itemId, rs.getString("item_name"),
                                rs.getString("item_description"), rs.getBigDecimal("item_price"),
                                rs.getInt("item_cart_id")));
                    }
                    int orderId = rs.getInt("order_id");
                    if (!rs.wasNull() && !orders.containsKey(orderId)) {
                        Customer customer = new Customer(rs.getInt("customer_id"), rs.getString("fname"),
                                rs.getString("lname"), rs.getString("phone"), rs.getString("email"),
                                new ArrayList<>());
                        Address address = new Address(rs.getInt("address_id"), rs.getString("street"),
                                rs.getString("city"), rs.getString("HouseNumber"),
                                rs.getString("zipcode"), new ArrayList<>());
                        orders.put(orderId, new Order(orderId, shoppingCart, customer, address));
                    }
                } while (rs.next());
                shoppingCart.getItems().addAll(items.values());
                shoppingCart.getOrders().addAll(orders.values());
                return shoppingCart;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load shopping cart " + shoppingCartId, e);
        }
    }
}
