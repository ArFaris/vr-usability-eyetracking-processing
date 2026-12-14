package datasource.repository;

import datasource.Database;
import datasource.mapper.AreaOfInterestMapper;
import domain.model.AreaOfInterest;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcAreaOfInterestRepository {
    private static final String SELECT =
            "select id, name, x_min, x_max, y_min, y_max from area_of_interest";

    public List<AreaOfInterest> findByApplicationId(UUID applicationId) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findByApplicationId(connection, applicationId);
        }
    }

    List<AreaOfInterest> findByApplicationId(Connection connection, UUID applicationId) throws SQLException {
        // Deterministic order matters if a point lies in several zones.
        return JdbcQueries.list(connection, SELECT
                + " where application_id = ? order by x_min, y_min, x_max, y_max, name, id",
                AreaOfInterestMapper::toDomain, applicationId);
    }

    public Optional<AreaOfInterest> findById(UUID id) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return JdbcQueries.one(connection, SELECT + " where id = ?",
                    AreaOfInterestMapper::toDomain, id);
        }
    }
}
