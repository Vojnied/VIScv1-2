package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal JdbcTemplate-style helper. Lives in infrastructure.sql on purpose:
 * java.sql must not leak into the other packages.
 */
public class Jdbc {

    private final SqlConnectionProvider provider;

    public Jdbc(SqlConnectionProvider provider) {
        this.provider = provider;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    public <T> List<T> query(String sql, Object[] params, RowMapper<T> mapper) {
        Connection connection = provider.get();
        boolean owned = !provider.hasTransactionConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw translate(e);
        } finally {
            if (owned) {
                closeQuietly(connection);
            }
        }
    }

    public int update(String sql, Object[] params) {
        Connection connection = provider.get();
        boolean owned = !provider.hasTransactionConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        } finally {
            if (owned) {
                closeQuietly(connection);
            }
        }
    }

    public int insertReturningKey(String sql, Object[] params) {
        Connection connection = provider.get();
        boolean owned = !provider.hasTransactionConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DataAccessException("Insert did not return a generated id");
        } catch (SQLException e) {
            throw translate(e);
        } finally {
            if (owned) {
                closeQuietly(connection);
            }
        }
    }

    private static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object param = params[i];
            if (param instanceof LocalDate date) {
                ps.setDate(i + 1, java.sql.Date.valueOf(date));
            } else {
                ps.setObject(i + 1, param);
            }
        }
    }

    private static DataAccessException translate(SQLException e) {
        int code = e.getErrorCode();
        if (code == 2601 || code == 2627) {
            return new DataAccessException(
                    "Duplicate value violates a unique constraint: " + e.getMessage(), e);
        }
        return new DataAccessException("Database operation failed: " + e.getMessage(), e);
    }

    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // nothing useful to do
        }
    }
}
