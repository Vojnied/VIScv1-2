package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.service.ItemService;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;
    private final ItemViewMapper mapper;

    public List<ItemViewModel> getAllItems() {
        return mapper.toView(itemService.getAllItems());
    }
}
