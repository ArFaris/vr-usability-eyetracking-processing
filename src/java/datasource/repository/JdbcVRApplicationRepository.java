package datasource.repository;

import datasource.Database;
import datasource.mapper.VRApplicationMapper;
import domain.model.AreaOfInterest;
import domain.model.VRApplication;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcVRApplicationRepository {
    private static final String SELECT = "select id, name, version from vr_application";
    private final JdbcAreaOfInterestRepository aoiRepository = new JdbcAreaOfInterestRepository();

    public List<VRApplication> findAll() throws SQLException {
        try (Connection connection = Database.getConnection()) {
            List<VRApplication> applications = JdbcQueries.list(connection, SELECT + " order by name, version",
                    rs -> VRApplicationMapper.toDomain(rs, Collections.emptyList()));
            for (VRApplication application : applications) {
                loadAois(connection, application);
            }
            return applications;
        }
    }

    public Optional<VRApplication> findById(UUID id) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findById(connection, id);
        }
    }

    Optional<VRApplication> findById(Connection connection, UUID id) throws SQLException {
        Optional<VRApplication> application = JdbcQueries.one(connection, SELECT + " where id = ?",
                rs -> VRApplicationMapper.toDomain(rs, Collections.emptyList()), id);
        if (application.isPresent()) {
            loadAois(connection, application.get());
        }
        return application;
    }

    private void loadAois(Connection connection, VRApplication application) throws SQLException {
        for (AreaOfInterest aoi : aoiRepository.findByApplicationId(connection, application.getId())) {
            application.addAoi(aoi);
        }
    }
}
