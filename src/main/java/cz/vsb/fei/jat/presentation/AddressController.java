package cz.vsb.fei.jat.presentation;

import cz.vsb.fei.jat.objects.Address;
import cz.vsb.fei.jat.service.AddressService;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;
    private final AddressViewMapper mapper;

    public AddressViewModel createAddress(Address address) {
        return mapper.toView(addressService.createAddress(address));
    }

    public AddressViewModel getAddress(int addressId) {
        Address address = addressService.getAddress(addressId);
        return address == null ? null : mapper.toView(address);
    }
}
