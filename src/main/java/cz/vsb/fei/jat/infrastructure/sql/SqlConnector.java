package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.exception.DataAccessException;
import cz.vsb.fei.jat.repository.Connector;

import java.sql.Connection;
import java.sql.SQLException;

class SqlConnector implements Connector {

    private final Connection connection;

    SqlConnector(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Connection connection() {
        return connection;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot close the database connection", e);
        }
    }
}
