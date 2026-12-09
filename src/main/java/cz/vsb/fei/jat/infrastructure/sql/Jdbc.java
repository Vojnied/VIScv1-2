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
 * Minimal JdbcTemplate-style helper. One instance is bound to the one
 * connection shared by all repositories of a unit of work; the unit controls
 * the transaction and closes the connection, so this class never opens or
 * closes connections on its own. Lives in infrastructure.sql on purpose:
 * java.sql must not leak into the other packages.
 */
public class Jdbc {

    private final Connection connection;
    private long queryCount;

    public Jdbc(Connection connection) {
        this.connection = connection;
    }

    /**
     * Number of SELECT statements executed by this unit's Jdbc, used by tests
     * to prove that a cached findById does not query again. Writes are not
     * counted.
     */
    long queryCount() {
        return queryCount;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    public <T> List<T> query(String sql, Object[] params, RowMapper<T> mapper) {
        queryCount++;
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
        }
    }

    public int update(String sql, Object[] params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public int insertReturningKey(String sql, Object[] params) {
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
}
