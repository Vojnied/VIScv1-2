package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class MovieMapper {

    private MovieMapper() {
    }

    public static Movie map(ResultSet rs, String prefix, IdentityMap identityMap) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        Movie known = identityMap.get(Movie.class, id);
        if (known != null) {
            return known;
        }
        int year = rs.getInt(prefix + "release_year");
        Integer releaseYear = rs.wasNull() ? null : year;
        int minutes = rs.getInt(prefix + "duration_minutes");
        Integer durationMinutes = rs.wasNull() ? null : minutes;
        return identityMap.register(Movie.class, id, new Movie(
                id, rs.getString(prefix + "title"), releaseYear, durationMinutes));
    }
}
