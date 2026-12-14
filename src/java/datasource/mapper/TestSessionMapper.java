package datasource.mapper;

import domain.model.TestSession;
import domain.model.Respondent;
import domain.model.VRApplication;
import java.time.LocalDateTime;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class TestSessionMapper {
    private TestSessionMapper() {
    }

    public static TestSession toDomain(ResultSet rs, Respondent respondent, VRApplication application) throws SQLException {
        return new TestSession(
                rs.getObject("id", UUID.class),
                respondent,
                application,
                rs.getObject("session_date", LocalDateTime.class)
        );
    }
}
