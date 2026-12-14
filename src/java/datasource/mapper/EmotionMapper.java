package datasource.mapper;

import domain.model.Emotion;
import domain.model.EmotionCategory;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class EmotionMapper {
    private EmotionMapper() {
    }

    public static Emotion toDomain(ResultSet rs, EmotionCategory category) throws SQLException {
        return new Emotion(
                rs.getInt("id"),
                rs.getString("name"),
                category
        );
    }
}
