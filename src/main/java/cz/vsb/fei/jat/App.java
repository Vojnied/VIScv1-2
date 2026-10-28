package cz.vsb.fei.jat;

import cz.vsb.fei.jat.database.GlobalConnector;
import cz.vsb.fei.jat.database.IDataConnection;
import cz.vsb.fei.jat.database.SQLConnection;
import cz.vsb.fei.jat.presentation.AddressController;
import cz.vsb.fei.jat.presentation.AddressViewMapper;
import cz.vsb.fei.jat.presentation.CustomerController;
import cz.vsb.fei.jat.presentation.CustomerViewMapper;
import cz.vsb.fei.jat.presentation.ItemController;
import cz.vsb.fei.jat.presentation.ItemViewMapper;
import cz.vsb.fei.jat.presentation.OrderController;
import cz.vsb.fei.jat.presentation.OrderPrinter;
import cz.vsb.fei.jat.presentation.OrderViewMapper;
import cz.vsb.fei.jat.presentation.OrderViewModel;
import cz.vsb.fei.jat.presentation.ShoppingCartController;
import cz.vsb.fei.jat.presentation.ShoppingCartViewMapper;
import cz.vsb.fei.jat.service.AddressEntityMapper;
import cz.vsb.fei.jat.service.AddressServiceImpl;
import cz.vsb.fei.jat.service.CustomerEntityMapper;
import cz.vsb.fei.jat.service.CustomerServiceImpl;
import cz.vsb.fei.jat.service.ItemEntityMapper;
import cz.vsb.fei.jat.service.ItemServiceImpl;
import cz.vsb.fei.jat.service.OrderEntityMapper;
import cz.vsb.fei.jat.service.OrderServiceImpl;
import cz.vsb.fei.jat.service.ShoppingCartEntityMapper;
import cz.vsb.fei.jat.service.ShoppingCartServiceImpl;

public class App {

    private static final int SAMPLE_ID = 1;

    public static void main(String[] args) {
        GlobalConnector.setConnection(new SQLConnection());
        IDataConnection connection = GlobalConnector.getConnection();

        ItemController itemController = new ItemController(
                new ItemServiceImpl(connection.createItemDao(), new ItemEntityMapper()),
                new ItemViewMapper());

        CustomerController customerController = new CustomerController(
                new CustomerServiceImpl(connection.createCustomerDao(), new CustomerEntityMapper()),
                new CustomerViewMapper());

        AddressController addressController = new AddressController(
                new AddressServiceImpl(connection.createAddressDao(), new AddressEntityMapper()),
                new AddressViewMapper());

        ShoppingCartController shoppingCartController = new ShoppingCartController(
                new ShoppingCartServiceImpl(connection.createShoppingCartDao(), new ShoppingCartEntityMapper()),
                new ShoppingCartViewMapper());

        OrderController orderController = new OrderController(
                new OrderServiceImpl(connection.createOrderDao(), new OrderEntityMapper()),
                new OrderViewMapper());

        int orderId = SAMPLE_ID;
        printOrder(orderController, orderId);
    }

    private static void printOrder(OrderController orderController, int orderId) {
        System.out.println("=== Order " + orderId + " ===");
        OrderViewModel order = orderController.getOrder(orderId);
        if (order == null) {
            System.out.println("Order " + orderId + " was not found.");
            return;
        }
        OrderPrinter.print(order);
    }
}

