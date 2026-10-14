package cz.vsb.fei.jat.presentation;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@ToString
public class ItemViewModel {
    private int id;
    private String name;
    private String description;
    private String displayPrice;
}
