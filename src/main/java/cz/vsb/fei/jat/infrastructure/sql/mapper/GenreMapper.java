package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Genre;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class GenreMapper {

    private GenreMapper() {
    }

    public static Genre map(ResultSet rs, String prefix) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        return new Genre(id, rs.getString(prefix + "name"));
    }
}
