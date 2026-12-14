package datasource.mapper;

import domain.model.FacialExpressionEvent;
import domain.model.Emotion;
import java.util.UUID;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class FacialExpressionEventMapper {
    private FacialExpressionEventMapper() {
    }

    public static FacialExpressionEvent toDomain(ResultSet rs, Emotion emotion) throws SQLException {
        return new FacialExpressionEvent(
                rs.getObject("id", UUID.class),
                DurationMapper.toDomain(rs),
                emotion,
                rs.getDouble("intensity")
        );
    }
}
