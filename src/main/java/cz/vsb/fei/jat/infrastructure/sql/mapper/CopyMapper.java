package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * MovieCopy columns use the given prefix; the nested movie uses
 * prefix + "movie_" and the nested branch prefix + "branch_".
 */
public final class CopyMapper {

    private CopyMapper() {
    }

    public static MovieCopy map(ResultSet rs, String prefix, IdentityMap identityMap)
            throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        MovieCopy known = identityMap.get(MovieCopy.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(MovieCopy.class, id, new MovieCopy(
                id,
                MovieMapper.map(rs, prefix + "movie_", identityMap),
                BranchMapper.map(rs, prefix + "branch_", identityMap),
                Format.fromDb(rs.getString(prefix + "format")),
                CopyCondition.fromDb(rs.getString(prefix + "condition"))));
    }
}
