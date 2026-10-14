package cz.vsb.fei.jat.objects;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Order {
    private int id;
    private Address address;
}
