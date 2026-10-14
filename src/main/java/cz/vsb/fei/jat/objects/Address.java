package cz.vsb.fei.jat.objects;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;

@AllArgsConstructor
@Getter
public class Address {
    private int id;
    private String street;
    private String city;
    private String houseNumber;
    private String zipCode;
    private ArrayList<Order> orders;
}
