package cz.vsb.fei.jat.presentation;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@ToString
public class OrderViewModel {
    private int id;
    private CustomerViewModel customer;
    private AddressViewModel address;
    private ShoppingCartViewModel shoppingCart;
    private List<ItemViewModel> items;
}
