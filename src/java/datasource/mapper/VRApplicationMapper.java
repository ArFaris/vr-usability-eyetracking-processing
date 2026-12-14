package datasource.mapper;

import domain.model.VRApplication;
import domain.model.AreaOfInterest;
import java.util.List;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class VRApplicationMapper {
    private VRApplicationMapper() {
    }

    public static VRApplication toDomain(ResultSet rs, List<AreaOfInterest> areasOfInterest) throws SQLException {
        return new VRApplication(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("version"),
                areasOfInterest
        );
    }
}
