package cz.vsb.fei.jat.presentation;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@ToString
public class AddressViewModel {
    private int id;
    private String street;
    private String city;
    private String houseNumber;
    private String zipCode;
}
