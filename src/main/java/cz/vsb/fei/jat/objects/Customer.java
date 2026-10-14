package cz.vsb.fei.jat.objects;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;

@AllArgsConstructor
@Getter
public class Customer {
    private int id;
    private String fname;
    private String lname;
    private String phone;
    private String email;
    private ArrayList<Order> orders;
}
