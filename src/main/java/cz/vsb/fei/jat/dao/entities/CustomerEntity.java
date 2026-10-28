package cz.vsb.fei.jat.dao.entities;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CustomerEntity {
    private int id;
    private String fname;
    private String lname;
    private String phone;
    private String email;
}
