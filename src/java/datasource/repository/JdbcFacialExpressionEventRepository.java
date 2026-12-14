package datasource.repository;

import datasource.Database;
import datasource.mapper.FacialExpressionEventMapper;
import domain.model.Emotion;
import domain.model.FacialExpressionEvent;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class JdbcFacialExpressionEventRepository {
    private static final String SELECT =
            "select id, emotion_id, intensity, "
            + "extract(epoch from exact_time) as exact_time_seconds, "
            + "extract(year from exact_time) as exact_time_years, "
            + "extract(month from exact_time) as exact_time_months "
            + "from facial_expression_event where session_id = ? order by exact_time, id";
    private final JdbcEmotionRepository emotionRepository = new JdbcEmotionRepository();

    public List<FacialExpressionEvent> findBySessionId(UUID sessionId) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findBySessionId(connection, sessionId, emotionRepository.findAll(connection));
        }
    }

    List<FacialExpressionEvent> findBySessionId(Connection connection, UUID sessionId, List<Emotion> emotions)
            throws SQLException {
        Map<Integer, Emotion> byId = new HashMap<>();
        for (Emotion emotion : emotions) {
            byId.put(emotion.getId(), emotion);
        }
        return JdbcQueries.list(connection, SELECT, rs -> {
            Emotion emotion = byId.get(rs.getInt("emotion_id"));
            if (emotion == null) {
                throw new SQLException("Emotion not found: " + rs.getInt("emotion_id"));
            }
            return FacialExpressionEventMapper.toDomain(rs, emotion);
        }, sessionId);
    }
}
