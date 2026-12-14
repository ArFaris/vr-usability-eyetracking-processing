package datasource.mapper;

import domain.model.Respondent;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class RespondentMapper {
    private RespondentMapper() {
    }

    public static Respondent toDomain(ResultSet rs) throws SQLException {
        return new Respondent(
                rs.getObject("id", UUID.class),
                rs.getInt("age"),
                rs.getString("gender"),
                rs.getString("vision_correction")
        );
    }
}
