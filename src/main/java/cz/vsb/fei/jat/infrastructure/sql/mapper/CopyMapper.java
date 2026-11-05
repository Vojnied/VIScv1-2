package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.MovieCopy;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * MovieCopy columns use the given prefix; the nested movie uses
 * prefix + "movie_" and the nested branch prefix + "branch_".
 */
public final class CopyMapper {

    private CopyMapper() {
    }

    public static MovieCopy map(ResultSet rs, String prefix) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        return new MovieCopy(
                id,
                MovieMapper.map(rs, prefix + "movie_"),
                BranchMapper.map(rs, prefix + "branch_"),
                Format.fromDb(rs.getString(prefix + "format")),
                CopyCondition.fromDb(rs.getString(prefix + "condition")));
    }
}
