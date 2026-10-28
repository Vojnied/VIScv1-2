package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.AddressEntity;
import cz.vsb.fei.jat.objects.Address;

public interface IAddressDao {
    int createAddress(AddressEntity address);
    Address getAddress(int addressId);
}
