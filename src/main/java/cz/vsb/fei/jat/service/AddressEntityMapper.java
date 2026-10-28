package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.entities.AddressEntity;
import cz.vsb.fei.jat.objects.Address;
import java.util.ArrayList;

public class AddressEntityMapper {

    public Address toDomain(AddressEntity e) {
        return new Address(e.getId(), e.getStreet(), e.getCity(), e.getHouseNumber(),
                e.getZipCode(), new ArrayList<>());
    }

    public AddressEntity toEntity(Address a) {
        return new AddressEntity(a.getId(), a.getStreet(), a.getCity(), a.getHouseNumber(), a.getZipCode());
    }
}
