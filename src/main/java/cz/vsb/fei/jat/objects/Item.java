package cz.vsb.fei.jat.objects;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@AllArgsConstructor
@Getter
public class Item {
    private int id;
    private String name;
    private String description;
    private BigDecimal price;
    private int shoppingCartId;

    public BigDecimal getPriceWithVat() {
        return price.multiply(new BigDecimal("1.21"));
    }
}
