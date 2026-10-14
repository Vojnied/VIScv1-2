package cz.vsb.fei.jat;

import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.database.GlobalConnector;
import cz.vsb.fei.jat.database.TextConnection;
import cz.vsb.fei.jat.objects.Address;
import cz.vsb.fei.jat.objects.Customer;
import cz.vsb.fei.jat.objects.Item;
import cz.vsb.fei.jat.objects.Order;
import cz.vsb.fei.jat.objects.ShoppingCart;
import cz.vsb.fei.jat.presentation.ItemController;
import cz.vsb.fei.jat.presentation.ItemViewMapper;
import cz.vsb.fei.jat.service.ItemEntityMapper;
import cz.vsb.fei.jat.service.ItemService;
import cz.vsb.fei.jat.service.ItemServiceImpl;
import java.math.BigDecimal;
import java.util.ArrayList;

public class App {

    public static void main(String[] args) {
        GlobalConnector.setConnection(new TextConnection());
        IItemDao dao = GlobalConnector.getConnection().createItemDao();

        ItemService service = new ItemServiceImpl(dao, new ItemEntityMapper());
        ItemController controller = new ItemController(service, new ItemViewMapper());

        System.out.println("Items from data layer:");
        controller.getAllItems().forEach(System.out::println);

        // Addresses
        Address address1 = new Address(
                1,
                "Hlavni",
                "Ostrava",
                "123",
                "70030",
                new ArrayList<>()
        );

        Address address2 = new Address(
                2,
                "Masarykova",
                "Brno",
                "45",
                "60200",
                new ArrayList<>()
        );

        // Customers
        Customer customer1 = new Customer(
                1,
                "Jan",
                "Novak",
                "+420777111222",
                "jan.novak@email.cz",
                new ArrayList<>()
        );

        Customer customer2 = new Customer(
                2,
                "Petr",
                "Svoboda",
                "+420777333444",
                "petr.svoboda@email.cz",
                new ArrayList<>()
        );

        // Items
        Item item1 = new Item(
                1,
                "Keyboard",
                "Mechanical keyboard",
                new BigDecimal("799.99")
        );

        Item item2 = new Item(
                2,
                "Mouse",
                "Wireless mouse",
                new BigDecimal("499.99")
        );

        Item item3 = new Item(
                3,
                "Headphones",
                "Wireless headphones",
                new BigDecimal("1299.99")
        );

        // Orders
        Order order1 = new Order(
                1,
                address1
        );

        Order order2 = new Order(
                2,
                address2
        );

        // Shopping carts
        ShoppingCart cart1 = new ShoppingCart(
                1,
                new BigDecimal("1299.98"),
                new ArrayList<>(),
                new ArrayList<>()
        );

        ShoppingCart cart2 = new ShoppingCart(
                2,
                new BigDecimal("499.99"),
                new ArrayList<>(),
                new ArrayList<>()
        );

        // Add items to carts
        cart1.getItems().add(item1);
        cart1.getItems().add(item2);

        cart2.getItems().add(item3);

        // Add orders to addresses
        address1.getOrders().add(order1);
        address2.getOrders().add(order2);

        // Add orders to customers
        customer1.getOrders().add(order1);
        customer2.getOrders().add(order2);

        // Add orders to carts
        cart1.getOrders().add(order1);
        cart2.getOrders().add(order2);

        System.out.println("Customer: "
                + customer1.getFname() + " "
                + customer1.getLname());

        System.out.println("Address: "
                + address1.getStreet() + " "
                + address1.getHouseNumber() + ", "
                + address1.getCity());

        System.out.println("Cart 1 items:");

        for (Item item : cart1.getItems()) {
            System.out.println(
                    "- " + item.getName()
                            + ": " + item.getPrice()
            );
        }

        System.out.println("Cart 1 price: "
                + cart1.getCurrentPrice());

        System.out.println("Customer 1 orders: "
                + customer1.getOrders().size());
    }
}
