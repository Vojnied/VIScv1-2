package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.infrastructure.IdentityMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class CustomerMapper {

    private CustomerMapper() {
    }

    public static Customer map(ResultSet rs, String prefix, IdentityMap identityMap)
            throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        Customer known = identityMap.get(Customer.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Customer.class, id, new Customer(
                id,
                rs.getString(prefix + "first_name"),
                rs.getString(prefix + "last_name"),
                rs.getString(prefix + "phone")));
    }
}
