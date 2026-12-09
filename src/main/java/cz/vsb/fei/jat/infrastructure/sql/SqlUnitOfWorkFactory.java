package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.domain.exception.DataAccessException;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

//Opens a JDBC connection with auto-commit off for each unit of work
public class SqlUnitOfWorkFactory implements UnitOfWorkFactory {

    private final String url;
    private final String user;
    private final String password;

    public SqlUnitOfWorkFactory(AppConfig config) {
        this.url = "jdbc:sqlserver://" + config.dbHost() + ":" + config.dbPort()
                + ";databaseName=" + config.dbName()
                + ";encrypt=true;trustServerCertificate=true";
        this.user = config.dbUser();
        this.password = config.dbPassword();
    }

    @Override
    public UnitOfWork createUnit() {
        Connection connection;
        try {
            connection = DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open a database connection", e);
        }
        try {
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            closeQuietly(connection);
            throw new DataAccessException("Cannot start a transaction", e);
        }
        return new SqlUnitOfWork(new SqlConnector(connection));
    }

    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
        }
    }
}
