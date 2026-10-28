package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Address;

public class AddressViewMapper {

    public AddressViewModel toView(Address a) {
        return new AddressViewModel(a.getId(), a.getStreet(), a.getCity(),
                a.getHouseNumber(), a.getZipCode());
    }
}
