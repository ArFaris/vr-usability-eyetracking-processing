package datasource.repository;

import datasource.Database;
import datasource.mapper.GazePointMapper;
import domain.model.AreaOfInterest;
import domain.model.GazePoint;
import domain.model.VRApplication;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class JdbcGazePointRepository {
    private static final String SELECT =
            "select id, point_x, point_y, pupil_size, aoi_id, "
            + "extract(epoch from exact_time) as exact_time_seconds, "
            + "extract(year from exact_time) as exact_time_years, "
            + "extract(month from exact_time) as exact_time_months "
            + "from gaze_point where session_id = ? order by exact_time, id";

    public List<GazePoint> findBySessionId(UUID sessionId) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            UUID applicationId = JdbcQueries.require(JdbcQueries.one(connection,
                    "select application_id from test_session where id = ?",
                    rs -> rs.getObject("application_id", UUID.class), sessionId),
                    "Session not found: " + sessionId);
            VRApplication application = JdbcQueries.require(
                    new JdbcVRApplicationRepository().findById(connection, applicationId),
                    "Application not found: " + applicationId);
            return findBySessionId(connection, sessionId, application);
        }
    }

    List<GazePoint> findBySessionId(Connection connection, UUID sessionId, VRApplication application)
            throws SQLException {
        Map<UUID, AreaOfInterest> aois = new HashMap<>();
        for (AreaOfInterest aoi : application.getAreasOfInterest()) {
            aois.put(aoi.getId(), aoi);
        }
        return JdbcQueries.list(connection, SELECT, rs -> {
            UUID aoiId = rs.getObject("aoi_id", UUID.class);
            AreaOfInterest aoi = aoiId == null ? null : aois.get(aoiId);
            if (aoiId != null && aoi == null) {
                throw new SQLException("AOI does not belong to the session application: " + aoiId);
            }
            return GazePointMapper.toDomain(rs, aoi);
        }, sessionId);
    }
}
