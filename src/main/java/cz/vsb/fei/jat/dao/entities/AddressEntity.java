package cz.vsb.fei.jat.dao.entities;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AddressEntity {
    private int id;
    private String street;
    private String city;
    private String houseNumber;
    private String zipCode;
}
