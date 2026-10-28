package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.AddressSQLDao;
import cz.vsb.fei.jat.dao.CustomerSQLDao;
import cz.vsb.fei.jat.dao.IAddressDao;
import cz.vsb.fei.jat.dao.ICustomerDao;
import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.dao.IOrderDao;
import cz.vsb.fei.jat.dao.IShoppingCartDao;
import cz.vsb.fei.jat.dao.ItemSQLDao;
import cz.vsb.fei.jat.dao.OrderSQLDao;
import cz.vsb.fei.jat.dao.ShoppingCartSQLDao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class SQLConnection implements IDataConnection {

    private static final String HOST = System.getProperty("db.host", "localhost");
    private static final String PORT = System.getProperty("db.port", "1433");
    private static final String DATABASE = System.getProperty("db.name", "ShoppingProject");
    private static final String USER = System.getProperty("db.user", "vojnied2");
    private static final String PASSWORD = System.getProperty("db.password", "strong1234");

    private static final String URL =
            "jdbc:sqlserver://" + HOST + ":" + PORT + ";"
                    + "databaseName=" + DATABASE + ";"
                    + "encrypt=true;"
                    + "trustServerCertificate=true;"
                    + "user=" + USER + ";"
                    + "password=" + PASSWORD + ";";

    @Override
    public IItemDao createItemDao() {
        return new ItemSQLDao(this);
    }

    @Override
    public ICustomerDao createCustomerDao() {
        return new CustomerSQLDao(this);
    }

    @Override
    public IAddressDao createAddressDao() {
        return new AddressSQLDao(this);
    }

    @Override
    public IShoppingCartDao createShoppingCartDao() {
        return new ShoppingCartSQLDao(this);
    }

    @Override
    public IOrderDao createOrderDao() {
        return new OrderSQLDao(this);
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }
}
