package cz.vsb.fei.jat.presentation;

public final class OrderPrinter {

    private static final String INDENT = "  ";

    private OrderPrinter() {
    }

    public static void print(OrderViewModel order) {
        line(0, "Order");
        line(1, "id: " + order.getId());
        line(1, "Customer");
        printCustomer(order.getCustomer(), 2);
        line(1, "Address");
        printAddress(order.getAddress(), 2);
        line(1, "ShoppingCart");
        printShoppingCart(order.getShoppingCart(), 2);
        line(1, "Items (" + order.getItems().size() + ")");
        for (ItemViewModel item : order.getItems()) {
            printItem(item, 2);
        }
    }

    private static void printCustomer(CustomerViewModel customer, int level) {
        line(level, "id: " + customer.getId());
        line(level, "fname: " + customer.getFname());
        line(level, "lname: " + customer.getLname());
        line(level, "phone: " + customer.getPhone());
        line(level, "email: " + customer.getEmail());
    }

    private static void printAddress(AddressViewModel address, int level) {
        line(level, "id: " + address.getId());
        line(level, "street: " + address.getStreet());
        line(level, "city: " + address.getCity());
        line(level, "houseNumber: " + address.getHouseNumber());
        line(level, "zipCode: " + address.getZipCode());
    }

    private static void printShoppingCart(ShoppingCartViewModel shoppingCart, int level) {
        line(level, "id: " + shoppingCart.getId());
        line(level, "currentPrice: " + shoppingCart.getCurrentPrice());
    }

    private static void printItem(ItemViewModel item, int level) {
        line(level, "Item");
        line(level + 1, "id: " + item.getId());
        line(level + 1, "name: " + item.getName());
        line(level + 1, "description: " + item.getDescription());
        line(level + 1, "price: " + item.getDisplayPrice());
    }

    private static void line(int level, String text) {
        System.out.println(INDENT.repeat(level) + text);
    }
}
