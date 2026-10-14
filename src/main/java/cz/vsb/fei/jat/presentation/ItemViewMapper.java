package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Item;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

public class ItemViewMapper {

    public ItemViewModel toView(Item i) {
        String price = i.getPriceWithVat().setScale(2, RoundingMode.HALF_UP) + " Kč";
        return new ItemViewModel(i.getId(), i.getName(), i.getDescription(), price);
    }

    public List<ItemViewModel> toView(List<Item> items) {
        return items.stream().map(this::toView).collect(Collectors.toList());
    }
}
