package cz.vsb.fei.jat.dao.entities;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ShoppingCartEntity {
    private int id;
    private BigDecimal currentPrice;
}
