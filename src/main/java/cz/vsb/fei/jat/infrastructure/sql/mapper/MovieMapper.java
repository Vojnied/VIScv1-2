package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Movie;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class MovieMapper {

    private MovieMapper() {
    }

    public static Movie map(ResultSet rs, String prefix) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        int year = rs.getInt(prefix + "release_year");
        Integer releaseYear = rs.wasNull() ? null : year;
        int minutes = rs.getInt(prefix + "duration_minutes");
        Integer durationMinutes = rs.wasNull() ? null : minutes;
        return new Movie(id, rs.getString(prefix + "title"), releaseYear, durationMinutes);
    }
}
