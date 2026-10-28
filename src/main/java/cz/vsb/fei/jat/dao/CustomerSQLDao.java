package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.CustomerEntity;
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
public class CustomerSQLDao implements ICustomerDao {

    private final SQLConnection connection;

    @Override
    public int createCustomer(CustomerEntity customer) {
        String sql = "INSERT INTO Customer (fname, lname, phone, email) VALUES (?, ?, ?, ?)";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getFname());
            ps.setString(2, customer.getLname());
            ps.setString(3, customer.getPhone());
            ps.setString(4, customer.getEmail());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Creating customer did not return a generated id");
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create customer", e);
        }
    }

    @Override
    public Customer getCustomer(int customerId) {
        String sql = "SELECT c.id AS customer_id, c.fname, c.lname, c.phone, c.email, "
                + "o.id AS order_id, "
                + "a.id AS address_id, a.street, a.city, a.HouseNumber, a.zipcode, "
                + "sc.id AS cart_id, sc.current_price, "
                + "i.id AS item_id, i.name AS item_name, i.description AS item_description, "
                + "i.price AS item_price, i.shopping_cart_id AS item_cart_id "
                + "FROM Customer c "
                + "LEFT JOIN [Order] o ON o.customer_id = c.id "
                + "LEFT JOIN Address a ON a.id = o.address_id "
                + "LEFT JOIN ShoppingCart sc ON sc.id = o.shopping_cart_id "
                + "LEFT JOIN Item i ON i.shopping_cart_id = sc.id "
                + "WHERE c.id = ? "
                + "ORDER BY o.id, i.id";
        try (Connection c = connection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Customer customer = new Customer(rs.getInt("customer_id"), rs.getString("fname"),
                        rs.getString("lname"), rs.getString("phone"), rs.getString("email"),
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
                        Address address = new Address(rs.getInt("address_id"), rs.getString("street"),
                                rs.getString("city"), rs.getString("HouseNumber"),
                                rs.getString("zipcode"), new ArrayList<>());
                        ShoppingCart shoppingCart = new ShoppingCart(rs.getInt("cart_id"),
                                rs.getBigDecimal("current_price"), currentItems, new ArrayList<>());
                        currentOrder = new Order(orderId, shoppingCart, customer, address);
                        customer.getOrders().add(currentOrder);
                    }
                    int itemId = rs.getInt("item_id");
                    if (!rs.wasNull()) {
                        currentItems.add(new Item(itemId, rs.getString("item_name"),
                                rs.getString("item_description"), rs.getBigDecimal("item_price"),
                                rs.getInt("item_cart_id")));
                    }
                } while (rs.next());
                return customer;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to load customer " + customerId, e);
        }
    }
}
