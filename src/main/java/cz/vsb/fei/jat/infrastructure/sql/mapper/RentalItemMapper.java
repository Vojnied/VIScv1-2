package cz.vsb.fei.jat.infrastructure.sql.mapper;

import cz.vsb.fei.jat.domain.RentalItem;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * RentalItem columns use the given prefix; the nested copy uses
 * prefix + "copy_".
 */
public final class RentalItemMapper {

    private RentalItemMapper() {
    }

    public static RentalItem map(ResultSet rs, String prefix) throws SQLException {
        int id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }
        return new RentalItem(
                id,
                CopyMapper.map(rs, prefix + "copy_"),
                rs.getObject(prefix + "due_date", LocalDate.class),
                rs.getObject(prefix + "return_date", LocalDate.class),
                rs.getBigDecimal(prefix + "price"));
    }
}
