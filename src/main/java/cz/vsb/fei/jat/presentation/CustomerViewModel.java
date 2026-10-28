package cz.vsb.fei.jat.presentation;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@ToString
public class CustomerViewModel {
    private int id;
    private String fname;
    private String lname;
    private String phone;
    private String email;
}
