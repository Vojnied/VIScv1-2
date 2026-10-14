package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.dao.ItemSQLDao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class SQLConnection implements IDataConnection {

    private static final String URL =
            "jdbc:sqlserver://localhost:1433;" +
                    "databaseName=ShoppingProject;" +
                    "encrypt=true;" +
                    "trustServerCertificate=true;" +
                    "integratedSecurity=true;";

    @Override
    public IItemDao createItemDao() {
        return new ItemSQLDao(this);
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }
}
