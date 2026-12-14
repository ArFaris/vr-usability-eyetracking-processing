package datasource.mapper;

import domain.model.AreaOfInterest;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class AreaOfInterestMapper {
    private AreaOfInterestMapper() {
    }

    public static AreaOfInterest toDomain(ResultSet rs) throws SQLException {
        return new AreaOfInterest(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getInt("x_min"),
                rs.getInt("x_max"),
                rs.getInt("y_min"),
                rs.getInt("y_max")
        );
    }
}
