package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.AddressEntity;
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
public class AddressSQLDao implements IAddressDao {

    private final SQLConnection connection;

    @Override
    public int createAddress(AddressEntity address) {
        String sql = "INSERT INTO Address (street, city, HouseNumber, zipcode) VALUES (?, ?, ?, ?)";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, address.getStreet());
            ps.setString(2, address.getCity());
            ps.setString(3, address.getHouseNumber());
            ps.setString(4, address.getZipCode());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Creating address did not return a generated id");
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create address", e);
        }
    }

    @Override
    public Address getAddress(int addressId) {
        String sql = "SELECT a.id AS address_id, a.street, a.city, a.HouseNumber, a.zipcode, "
                + "o.id AS order_id, "
                + "c.id AS customer_id, c.fname, c.lname, c.phone, c.email, "
                + "sc.id AS cart_id, sc.current_price, "
                + "i.id AS item_id, i.name AS item_name, i.description AS item_description, "
                + "i.price AS item_price, i.shopping_cart_id AS item_cart_id "
                + "FROM Address a "
                + "LEFT JOIN [Order] o ON o.address_id = a.id "
                + "LEFT JOIN Customer c ON c.id = o.customer_id "
                + "LEFT JOIN ShoppingCart sc ON sc.id = o.shopping_cart_id "
                + "LEFT JOIN Item i ON i.shopping_cart_id = sc.id "
                + "WHERE a.id = ? "
                + "ORDER BY o.id, i.id";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Address address = new Address(rs.getInt("address_id"), rs.getString("street"),
                        rs.getString("city"), rs.getString("HouseNumber"), rs.getString("zipcode"),
                        new ArrayList<>());
                Order currentOrder = null;
                ArrayList<Item> currentItems = null;
                do {
                    int orderId = rs.getInt("order_id");
                    if (rs.wasNull()) {
                        continue;
                    }
                    if (currentOrder == null || currentOrder.getId() != orderId) {
                        currentItems = new ArrayList<>();
                        Customer customer = new Customer(rs.getInt("customer_id"), rs.getString("fname"),
                                rs.getString("lname"), rs.getString("phone"), rs.getString("email"),
                                new ArrayList<>());
                        ShoppingCart shoppingCart = new ShoppingCart(rs.getInt("cart_id"),
                                rs.getBigDecimal("current_price"), currentItems, new ArrayList<>());
                        currentOrder = new Order(orderId, shoppingCart, customer, address);
                        address.getOrders().add(currentOrder);
                    }
                    int itemId = rs.getInt("item_id");
                    if (!rs.wasNull()) {
                        currentItems.add(new Item(itemId, rs.getString("item_name"),
                                rs.getString("item_description"), rs.getBigDecimal("item_price"),
                                rs.getInt("item_cart_id")));
                    }
                } while (rs.next());
                return address;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load address " + addressId, e);
        }
    }
}
