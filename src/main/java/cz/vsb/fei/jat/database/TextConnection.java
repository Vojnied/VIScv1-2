package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.IAddressDao;
import cz.vsb.fei.jat.dao.ICustomerDao;
import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.dao.IOrderDao;
import cz.vsb.fei.jat.dao.IShoppingCartDao;
import cz.vsb.fei.jat.dao.ItemTextDao;
import java.nio.file.Path;

public class TextConnection implements IDataConnection {

    @Override
    public IItemDao createItemDao() {
        return new ItemTextDao(Path.of("items.txt"));
    }

    @Override
    public ICustomerDao createCustomerDao() {
        throw new UnsupportedOperationException("Text storage does not support customers.");
    }

    @Override
    public IAddressDao createAddressDao() {
        throw new UnsupportedOperationException("Text storage does not support addresses.");
    }

    @Override
    public IShoppingCartDao createShoppingCartDao() {
        throw new UnsupportedOperationException("Text storage does not support shopping carts.");
    }

    @Override
    public IOrderDao createOrderDao() {
        throw new UnsupportedOperationException("Text storage does not support orders.");
    }
}
