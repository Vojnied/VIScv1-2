package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class ActorMapper {

    private ActorMapper() {
    }

    public static Actor map(ResultSet rs, String prefix, IdentityMap identityMap) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        Actor known = identityMap.get(Actor.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Actor.class, id, new Actor(
                id,
                rs.getString(prefix + "first_name"),
                rs.getString(prefix + "last_name")));
    }
}
