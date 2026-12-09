package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class BranchMapper {

    private BranchMapper() {
    }

    public static RentalBranch map(ResultSet rs, String prefix, IdentityMap identityMap)
            throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        RentalBranch known = identityMap.get(RentalBranch.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(RentalBranch.class, id, new RentalBranch(
                id,
                rs.getString(prefix + "name"),
                rs.getString(prefix + "address")));
    }
}
