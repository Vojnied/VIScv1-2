package cz.vsb.fei.jat.dao.entities;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class OrderEntity {
    private int id;
    private int shoppingCartId;
    private int customerId;
    private int addressId;
}
