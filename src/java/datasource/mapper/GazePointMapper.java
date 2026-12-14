package datasource.mapper;

import domain.model.GazePoint;
import domain.model.AreaOfInterest;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class GazePointMapper {
    private GazePointMapper() {
    }

    public static GazePoint toDomain(ResultSet rs, AreaOfInterest aoi) throws SQLException {
        return new GazePoint(
                rs.getObject("id", UUID.class),
                DurationMapper.toDomain(rs),
                rs.getInt("point_x"),
                rs.getInt("point_y"),
                rs.getDouble("pupil_size"),
                aoi
        );
    }
}
