package cz.vsb.fei.jat.dao.entities;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ItemEntity {
    private int id;
    private String name;
    private String description;
    private BigDecimal price;
    private int shoppingCartId;
}
