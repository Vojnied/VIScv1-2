package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.objects.Address;

public interface AddressService {
    Address createAddress(Address address);
    Address getAddress(int addressId);
}
