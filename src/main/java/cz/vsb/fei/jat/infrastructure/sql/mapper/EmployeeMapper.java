package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Employee columns use the given prefix; the nested branch uses
 * prefix + "branch_".
 */
public final class EmployeeMapper {

    private EmployeeMapper() {
    }

    public static Employee map(ResultSet rs, String prefix, IdentityMap identityMap)
            throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        Employee known = identityMap.get(Employee.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Employee.class, id, new Employee(
                id,
                BranchMapper.map(rs, prefix + "branch_", identityMap),
                rs.getString(prefix + "first_name"),
                rs.getString(prefix + "last_name")));
    }
}
