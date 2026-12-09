package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.UserRole;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class UserMapper {

    private UserMapper() {
    }

    public static User map(ResultSet rs, String prefix, IdentityMap identityMap)
            throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        User known = identityMap.get(User.class, id);
        if (known != null) {
            return known;
        }
        Integer customerId = rs.getInt(prefix + "customer_id");
        if (rs.wasNull()) {
            customerId = null;
        }
        Integer employeeId = rs.getInt(prefix + "employee_id");
        if (rs.wasNull()) {
            employeeId = null;
        }
        return identityMap.register(User.class, id, new User(
                id,
                rs.getString(prefix + "username"),
                rs.getString(prefix + "password"),
                UserRole.fromDb(rs.getString(prefix + "user_role")),
                customerId,
                employeeId));
    }
}
