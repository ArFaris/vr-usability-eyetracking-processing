package datasource.repository;

import datasource.Database;
import datasource.mapper.TestSessionMapper;
import domain.model.Emotion;
import domain.model.GazePoint;
import domain.model.FacialExpressionEvent;
import domain.model.Respondent;
import domain.model.TestSession;
import domain.model.VRApplication;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class JdbcTestSessionRepository {
    private final JdbcRespondentRepository respondentRepository = new JdbcRespondentRepository();
    private final JdbcVRApplicationRepository applicationRepository = new JdbcVRApplicationRepository();
    private final JdbcEmotionRepository emotionRepository = new JdbcEmotionRepository();
    private final JdbcGazePointRepository gazeRepository = new JdbcGazePointRepository();
    private final JdbcFacialExpressionEventRepository facialRepository =
            new JdbcFacialExpressionEventRepository();

    public List<UUID> findAllIds() throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return JdbcQueries.list(connection,
                    "select id from test_session order by session_date, id",
                    rs -> rs.getObject("id", UUID.class));
        }
    }

    /** Loads one session, its respondent, app, AOIs and both telemetry collections. */
    public Optional<TestSession> findById(UUID sessionId) throws SQLException {
        Objects.requireNonNull(sessionId, "sessionId");
        try (Connection connection = Database.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);
            try {
                Optional<TestSession> result = JdbcQueries.one(connection,
                        "select id, respondent_id, application_id, session_date "
                                + "from test_session where id = ?", rs -> {
                            UUID respondentId = rs.getObject("respondent_id", UUID.class);
                            UUID applicationId = rs.getObject("application_id", UUID.class);
                            Respondent respondent = JdbcQueries.require(
                                    respondentRepository.findById(connection, respondentId),
                                    "Respondent not found: " + respondentId);
                            VRApplication application = JdbcQueries.require(
                                    applicationRepository.findById(connection, applicationId),
                                    "Application not found: " + applicationId);
                            return TestSessionMapper.toDomain(rs, respondent, application);
                        }, sessionId);
                if (result.isPresent()) {
                    TestSession session = result.get();
                    for (GazePoint point : gazeRepository.findBySessionId(
                            connection, sessionId, session.getApplication())) {
                        session.addGazePoint(point);
                    }
                    List<Emotion> emotions = emotionRepository.findAll(connection);
                    for (FacialExpressionEvent event : facialRepository.findBySessionId(
                            connection, sessionId, emotions)) {
                        session.addFacialEvent(event);
                    }
                }
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    /**
     * Persists results of the existing Java algorithms.
     * removedBlinkIds must be the IDs removed by filterBlinks().
     * The session must contain ALL remaining gaze points after assignAoi().
     * The method does not calculate AOIs or decide which points are blinks.
     */
    public void saveAnalysis(TestSession session, Collection<UUID> removedBlinkIds) throws SQLException {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(removedBlinkIds, "removedBlinkIds");
        UUID sessionId = session.getId();
        Set<UUID> removed = new HashSet<>(removedBlinkIds);
        if (removed.contains(null) || removed.size() != removedBlinkIds.size()) {
            throw new IllegalArgumentException("Removed IDs must be non-null and unique");
        }

        Map<UUID, GazePoint> retained = new HashMap<>();
        for (GazePoint point : session.getGazePoints()) {
            UUID id = Objects.requireNonNull(point.getId(), "gaze point ID");
            if (removed.contains(id) || retained.put(id, point) != null) {
                throw new IllegalArgumentException("Duplicate or conflicting gaze point ID: " + id);
            }
            if (point.isBlink()) {
                throw new IllegalArgumentException("Unfiltered blink in session: " + id);
            }
        }

        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                UUID applicationId = JdbcQueries.require(JdbcQueries.one(connection,
                        "select application_id from test_session where id = ? for update",
                        rs -> rs.getObject("application_id", UUID.class), sessionId),
                        "Session not found: " + sessionId);
                if (!applicationId.equals(session.getApplication().getId())) {
                    throw new SQLException("Session application mismatch");
                }

                Set<UUID> allowedAois = new HashSet<>(JdbcQueries.list(connection,
                        "select id from area_of_interest where application_id = ? for share",
                        rs -> rs.getObject("id", UUID.class), applicationId));

                // Lock and verify the complete set before modifying it.
                // Prevents a partially loaded session from deleting unrelated telemetry.
                Map<UUID, Boolean> stored = new HashMap<>();
                JdbcQueries.list(connection,
                        "select id, pupil_size from gaze_point where session_id = ? for update", rs -> {
                            stored.put(rs.getObject("id", UUID.class), rs.getDouble("pupil_size") == 0.0);
                            return Boolean.TRUE;
                        }, sessionId);

                Set<UUID> expected = new HashSet<>(retained.keySet());
                expected.addAll(removed);
                if (!stored.keySet().equals(expected)) {
                    throw new SQLException("Session telemetry changed or was not loaded completely");
                }

                for (UUID id : removed) {
                    if (!Boolean.TRUE.equals(stored.get(id))) {
                        throw new SQLException("Cannot remove a non-blink point: " + id);
                    }
                }
                for (Map.Entry<UUID, GazePoint> entry : retained.entrySet()) {
                    if (Boolean.TRUE.equals(stored.get(entry.getKey()))) {
                        throw new SQLException("Stored blink was not removed: " + entry.getKey());
                    }
                    if (entry.getValue().getAoi().isPresent()
                            && !allowedAois.contains(entry.getValue().getAoi().get().getId())) {
                        throw new SQLException("AOI belongs to another application");
                    }
                }

                try (PreparedStatement delete = connection.prepareStatement(
                        "delete from gaze_point where id = ? and session_id = ? and pupil_size = 0")) {
                    for (UUID id : removed) {
                        delete.setObject(1, id);
                        delete.setObject(2, sessionId);
                        delete.addBatch();
                    }
                    if (!removed.isEmpty()) {
                        checkBatch(delete.executeBatch(), removed.size());
                    }
                }

                try (PreparedStatement update = connection.prepareStatement(
                        "update gaze_point set aoi_id = ? where id = ? and session_id = ?")) {
                    for (GazePoint point : retained.values()) {
                        if (point.getAoi().isPresent()) {
                            update.setObject(1, point.getAoi().get().getId());
                        } else {
                            update.setNull(1, Types.OTHER);
                        }
                        update.setObject(2, point.getId());
                        update.setObject(3, sessionId);
                        update.addBatch();
                    }
                    if (!retained.isEmpty()) {
                        checkBatch(update.executeBatch(), retained.size());
                    }
                }

                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private static void checkBatch(int[] counts, int expected) throws SQLException {
        if (counts.length != expected) {
            throw new SQLException("Unexpected batch result length");
        }
        for (int count : counts) {
            if (count != 1 && count != Statement.SUCCESS_NO_INFO) {
                throw new SQLException("Unexpected batch update count: " + count);
            }
        }
    }

    private static void rollback(Connection connection, Throwable error) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            error.addSuppressed(rollbackError);
        }
    }
}
