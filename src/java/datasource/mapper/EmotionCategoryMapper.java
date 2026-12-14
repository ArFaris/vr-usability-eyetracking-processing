package datasource.mapper;

import domain.model.EmotionCategory;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class EmotionCategoryMapper {
    private EmotionCategoryMapper() {
    }

    public static EmotionCategory toDomain(ResultSet rs) throws SQLException {
        return new EmotionCategory(
                rs.getInt("id"),
                rs.getString("name")
        );
    }
}
