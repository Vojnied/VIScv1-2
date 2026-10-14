package cz.vsb.fei.jat.objects;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;

@AllArgsConstructor
@Getter
public class ShoppingCart {
    private int id;
    private BigDecimal currentPrice;
    private ArrayList<Item> items;
    private ArrayList<Order> orders;

    public BigDecimal calculateTotalPrice() {
        return items.stream()
                .map(Item::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
