package datasource.repository;

import datasource.Database;
import datasource.mapper.EmotionCategoryMapper;
import domain.model.EmotionCategory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;


public class JdbcEmotionCategoryRepository {
    private static final String SELECT = "select id, name from emotion_category";

    public List<EmotionCategory> findAll() throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findAll(connection);
        }
    }

    List<EmotionCategory> findAll(Connection connection) throws SQLException {
        return JdbcQueries.list(connection, SELECT + " order by id", EmotionCategoryMapper::toDomain);
    }

    public Optional<EmotionCategory> findById(int id) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findById(connection, id);
        }
    }

    Optional<EmotionCategory> findById(Connection connection, int id) throws SQLException {
        return JdbcQueries.one(connection, SELECT + " where id = ?", EmotionCategoryMapper::toDomain, id);
    }
}
