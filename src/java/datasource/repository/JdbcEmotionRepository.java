package datasource.repository;

import datasource.Database;
import datasource.mapper.EmotionMapper;
import domain.model.Emotion;
import domain.model.EmotionCategory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcEmotionRepository {
    private static final String SELECT = "select id, name, category_id from emotion";

    private final JdbcEmotionCategoryRepository categoryRepository = new JdbcEmotionCategoryRepository();

    public List<Emotion> findAll() throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findAll(connection);
        }
    }

    List<Emotion> findAll(Connection connection) throws SQLException {
        Map<Integer, EmotionCategory> categories = new LinkedHashMap<>();
        for (EmotionCategory category : categoryRepository.findAll(connection)) {
            categories.put(category.getId(), category);
        }

        return JdbcQueries.list(connection, SELECT + " order by id", rs -> {
            EmotionCategory category = categories.get(rs.getInt("category_id"));
            if (category == null) {
                throw new SQLException("Emotion category not found");
            }
            Emotion emotion = EmotionMapper.toDomain(rs, category);
            category.addEmotion(emotion);
            return emotion;
        });
    }

    public Optional<Emotion> findById(int id) throws SQLException {
        // The dictionary is small; reading it once preserves the category's collection.
        return findAll().stream().filter(emotion -> emotion.getId() == id).findFirst();
    }
}
