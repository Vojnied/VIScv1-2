package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.dao.IAddressDao;
import cz.vsb.fei.jat.objects.Address;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final IAddressDao addressDao;
    private final AddressEntityMapper mapper;

    @Override
    public Address createAddress(Address address) {
        int id = addressDao.createAddress(mapper.toEntity(address));
        return new Address(id, address.getStreet(), address.getCity(),
                address.getHouseNumber(), address.getZipCode(), new ArrayList<>());
    }

    @Override
    public Address getAddress(int addressId) {
        return addressDao.getAddress(addressId);
    }
}
