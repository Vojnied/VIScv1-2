package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.objects.Item;
import java.util.List;

public interface ItemService {
    List<Item> getAllItems();
    Item createItem(Item item);
}
