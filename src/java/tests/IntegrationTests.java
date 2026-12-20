package tests;

import datasource.Database;
import datasource.repository.*;
import domain.model.*;
import domain.service.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.*;

public final class IntegrationTests {
    @FunctionalInterface
    private interface SqlAction { void run(Connection connection) throws SQLException; }

    public static void main(String[] args) throws Exception {
        try (Connection c = Database.getConnection()) {
            if (!c.isValid(5)) throw new SQLException("Invalid connection");
            System.out.println("PostgreSQL connected: " + c.getCatalog());
        }

        TestSuite suite = new TestSuite();
        try (DatabaseFixture f = DatabaseFixture.create()) {
            System.out.println("Isolated test session UUID: " + f.session);
            run(suite, f);
            suite.block("Удаление тестовых записей");
            suite.check("DB20", "CASCADE удаляет телеметрию и тестовые данные", java.util.Arrays.asList(0, 0, false), () -> {
                f.close();
                return java.util.Arrays.asList(f.count("gaze_point"), f.count("facial_expression_event"),
                        new JdbcTestSessionRepository().findById(f.session).isPresent());
            });
        }
        suite.finish();
    }

    private static void run(TestSuite s, DatabaseFixture f) throws Exception {
        JdbcTestSessionRepository repo = new JdbcTestSessionRepository();
        TelemetryDictionaries dictionaries = new TelemetryDictionaries(
                new JdbcEmotionCategoryRepository().findAll(), new JdbcEmotionRepository().findAll());
        SessionAnalyzer analyzer = new SessionAnalyzer(10, dictionaries);

        s.block("PostgreSQL — чтение через JDBC");
        s.check("DB01", "сессия есть в списке", true, () -> repo.findAllIds().contains(f.session));
        s.check("DB02", "неизвестная сессия отсутствует", false, () -> repo.findById(UUID.randomUUID()).isPresent());
        s.check("DB03", "8 сущностей: UUID, timestamp, AOI, телеметрия и emotion identity", java.util.Arrays.asList(
                f.session, f.respondent, f.application, f.date, 2, 5, 2, Duration.ofMillis(100), f.happy, f.joyCategory), () -> {
            TestSession loaded = load(repo, f);
            return java.util.Arrays.asList(loaded.getId(), loaded.getRespondent().getId(), loaded.getApplication().getId(),
                    loaded.getSessionDate(), loaded.getApplication().getAreasOfInterest().size(),
                    loaded.getGazePoints().size(), loaded.getFacialEvents().size(),
                    loaded.getGazePoints().get(1).getExactTime(),
                    loaded.getFacialEvents().get(0).getEmotion().getId(),
                    loaded.getFacialEvents().get(0).getEmotion().getCategory().getId());
        });
        s.check("DB04", "nullable aoi_id правильно становится Optional.empty", 5L, () ->
                load(repo, f).getGazePoints().stream().filter(p -> !p.getAoi().isPresent()).count());

        s.block("PostgreSQL — ограничения схемы (SQLSTATE)");
        s.check("DB05", "CHECK pupil_size >= 0", "23514", () -> rejected(c ->
                f.insertGaze(c, UUID.randomUUID(), 0, 0, -1, "0 seconds", f.session)));
        s.check("DB06", "CHECK intensity <= 1", "23514", () -> rejected(c ->
                f.insertEvent(c, UUID.randomUUID(), f.happy, 1.01, "0 seconds")));
        s.check("DB07", "CHECK exact_time >= 0", "23514", () -> rejected(c ->
                f.insertGaze(c, UUID.randomUUID(), 0, 0, 3, "-1 seconds", f.session)));
        s.check("DB08", "FK session_id", "23503", () -> rejected(c ->
                f.insertGaze(c, UUID.randomUUID(), 0, 0, 3, "0 seconds", UUID.randomUUID())));
        s.check("DB09", "UNIQUE name+version", "23505", () -> rejected(c ->
                DatabaseFixture.execute(c, "insert into vr_application(name,version) values (?, '1.0')", f.appName)));
        try (Connection c = Database.getConnection()) {
            int major = c.getMetaData().getDatabaseMajorVersion();
            String expectedState = restrictState(major);
            s.check("DB10", "PostgreSQL " + major + ": RESTRICT, респондент и связь сохранены",
                    Arrays.asList(expectedState, 1), () -> checkRestrict(c, f));
        }
        s.check("DB11", "CHECK age 1..120", "23514", () -> rejected(c ->
                DatabaseFixture.execute(c, "insert into respondent(age,gender,vision_correction) values (121,'F','none')")));

        s.block("PostgreSQL — целостность, запись и транзакции");
        s.check("DB12", "чужая AOI при чтении отвергается", "SQLException", () -> {
            try (Connection c = Database.getConnection()) {
                DatabaseFixture.execute(c, "update gaze_point set aoi_id = ? where id = ?", f.otherAoi, f.boundary);
            }
            try {
                return TestSuite.exceptionType(() -> repo.findById(f.session));
            } finally {
                try (Connection c = Database.getConnection()) {
                    DatabaseFixture.execute(c, "update gaze_point set aoi_id = null where id = ?", f.boundary);
                }
            }
        });
        s.check("DB13", "чужая AOI при записи — отказ, исходные 5 строк не изменились",
                java.util.Arrays.asList("SQLException", 5, 5L), () -> {
            TestSession loaded = load(repo, f);
            AnalysisResult result = analyzer.analyze(loaded);
            loaded.getGazePoints().get(0).setAoi(f.foreignAoi());
            String error = TestSuite.exceptionType(() -> { repo.saveAnalysis(loaded, result.getRemovedBlinkIds()); return null; });
            TestSession after = load(repo, f);
            return java.util.Arrays.asList(error, after.getGazePoints().size(),
                    after.getGazePoints().stream().filter(p -> !p.getAoi().isPresent()).count());
        });
        s.check("DB14", "нельзя удалить валидную точку вместо моргания", java.util.Arrays.asList("SQLException", 5), () -> {
            TestSession loaded = load(repo, f);
            AnalysisResult result = analyzer.analyze(loaded);
            Set<UUID> removed = new HashSet<>(result.getRemovedBlinkIds());
            List<GazePoint> retained = new ArrayList<>(loaded.getGazePoints());
            retained.removeIf(p -> p.getId().equals(f.inside));
            removed.add(f.inside);
            loaded.replaceGazePoints(retained);
            String error = TestSuite.exceptionType(() -> { repo.saveAnalysis(loaded, removed); return null; });
            return java.util.Arrays.asList(error, f.count("gaze_point"));
        });
        s.check("DB15", "rollback отменяет DELETE после ошибки CHECK", java.util.Arrays.asList("23514", 5), () -> {
            String code = rejected(c -> {
                DatabaseFixture.execute(c, "delete from gaze_point where id = ?", f.blink);
                f.insertGaze(c, UUID.randomUUID(), 0, 0, -1, "0 seconds", f.session);
            });
            return java.util.Arrays.asList(code, f.count("gaze_point"));
        });
        TestSession loaded = load(repo, f);
        AnalysisResult result = analyzer.analyze(loaded);
        s.check("DB16", "известный результат обоих алгоритмов", java.util.Arrays.asList(1, 4, 3.5, 0.2, f.anxiety), () -> {
            SessionMetrics m = result.getMetrics();
            return java.util.Arrays.asList(m.getRemovedBlinks(), m.getTotalGazePoints(), m.getAvgPupilPerAoi().get(f.speed),
                    m.getDwellTimePerAoi().get(f.speed), m.getPredominantEmotionIntensity().getId());
        });
        s.check("DB17", "COMMIT — 1 моргание удалено, 3 AOI назначены, 1 вне зоны, 2 события сохранены",
                java.util.Arrays.asList(4, 3, 1, 0, 2), () -> {
            repo.saveAnalysis(loaded, result.getRemovedBlinkIds());
            try (Connection c = Database.getConnection()) {
                return java.util.Arrays.asList(
                        DatabaseFixture.identity(c, "select count(*) from gaze_point where session_id = ?", f.session),
                        DatabaseFixture.identity(c, "select count(*) from gaze_point where session_id = ? and aoi_id is not null", f.session),
                        DatabaseFixture.identity(c, "select count(*) from gaze_point where session_id = ? and aoi_id is null", f.session),
                        DatabaseFixture.identity(c, "select count(*) from gaze_point where id = ?", f.blink),
                        DatabaseFixture.identity(c, "select count(*) from facial_expression_event where session_id = ?", f.session));
            }
        });
        s.check("DB18", "повторное чтение — точные UUID зон и NULL", java.util.Arrays.asList(f.speed, f.speed, f.road, "null"), () -> {
            TestSession after = load(repo, f);
            return java.util.Arrays.asList(aoi(after, f.boundary), aoi(after, f.inside), aoi(after, f.roadPoint), aoi(after, f.outside));
        });
        s.check("DB19", "повторная обработка идемпотентна по данным БД", java.util.Arrays.asList(0, 4), () -> {
            TestSession after = load(repo, f);
            AnalysisResult repeat = analyzer.analyze(after);
            repo.saveAnalysis(after, repeat.getRemovedBlinkIds());
            return java.util.Arrays.asList(repeat.getMetrics().getRemovedBlinks(), f.count("gaze_point"));
        });
    }

    private static Object aoi(TestSession s, UUID pointId) {
        return s.getGazePoints().stream().filter(p -> p.getId().equals(pointId)).findFirst().orElseThrow(java.util.NoSuchElementException::new)
                .getAoi().<Object>map(AreaOfInterest::getId).orElse("null");
    }

    private static TestSession load(JdbcTestSessionRepository repo, DatabaseFixture f) throws SQLException {
        return repo.findById(f.session).orElseThrow(java.util.NoSuchElementException::new);
    }

    static String restrictState(int major) {
        return major >= 18 ? "23001" : "23503";
    }

    static List<Object> checkRestrict(Connection c, DatabaseFixture f) throws SQLException {
        c.setAutoCommit(false);
        try {
            java.sql.Savepoint beforeDelete = c.setSavepoint();
            String actualState;
            try {
                DatabaseFixture.execute(c, "delete from respondent where id = ?", f.respondent);
                actualState = "DELETE succeeded";
            } catch (SQLException ex) {
                actualState = ex.getSQLState();
                c.rollback(beforeDelete);
            }
            int linked = DatabaseFixture.identity(c,
                    "select count(*) from respondent r join test_session s on s.respondent_id = r.id "
                    + "where r.id = ? and s.id = ?", f.respondent, f.session);
            return Arrays.<Object>asList(actualState, linked);
        } finally {
            c.rollback();
        }
    }

    private static String rejected(SqlAction action) throws Exception {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                return TestSuite.sqlState(() -> { action.run(c); return null; });
            } finally {
                c.rollback();
            }
        }
    }
}
