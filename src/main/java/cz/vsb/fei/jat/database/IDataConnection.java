package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.IAddressDao;
import cz.vsb.fei.jat.dao.ICustomerDao;
import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.dao.IOrderDao;
import cz.vsb.fei.jat.dao.IShoppingCartDao;

public interface IDataConnection {

    IItemDao createItemDao();

    ICustomerDao createCustomerDao();

    IAddressDao createAddressDao();

    IShoppingCartDao createShoppingCartDao();

    IOrderDao createOrderDao();
}
