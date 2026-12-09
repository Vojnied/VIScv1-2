package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class GenreMapper {

    private GenreMapper() {
    }

    public static Genre map(ResultSet rs, String prefix, IdentityMap identityMap) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        Genre known = identityMap.get(Genre.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Genre.class, id,
                new Genre(id, rs.getString(prefix + "name")));
    }
}
