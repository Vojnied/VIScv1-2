package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.domain.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Creates JDBC connections from AppConfig. Inside a transaction the connection
 * is kept in a ThreadLocal so every repository on that thread shares it.
 */
public class SqlConnectionProvider {

    private final String url;
    private final String user;
    private final String password;
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();

    public SqlConnectionProvider(AppConfig config) {
        this.url = "jdbc:sqlserver://" + config.dbHost() + ":" + config.dbPort()
                + ";databaseName=" + config.dbName()
                + ";encrypt=true;trustServerCertificate=true";
        this.user = config.dbUser();
        this.password = config.dbPassword();
    }

    public Connection get() {
        Connection active = transactionConnection.get();
        if (active != null) {
            return active;
        }
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open a database connection", e);
        }
    }

    public boolean hasTransactionConnection() {
        return transactionConnection.get() != null;
    }

    void beginTransaction() {
        if (hasTransactionConnection()) {
            return;
        }
        Connection connection = get();
        try {
            connection.setAutoCommit(false);
            transactionConnection.set(connection);
        } catch (SQLException e) {
            closeQuietly(connection);
            throw new DataAccessException("Cannot start a transaction", e);
        }
    }

    void commit() {
        Connection connection = transactionConnection.get();
        if (connection == null) {
            return;
        }
        try {
            connection.commit();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot commit the transaction", e);
        }
    }

    void rollback() {
        Connection connection = transactionConnection.get();
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot roll back the transaction", e);
        }
    }

    void endTransaction() {
        Connection connection = transactionConnection.get();
        transactionConnection.remove();
        if (connection == null) {
            return;
        }
        try {
            connection.setAutoCommit(true);
        } catch (SQLException ignored) {
            // closing below is what matters
        }
        closeQuietly(connection);
    }

    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // nothing useful to do
        }
    }
}
