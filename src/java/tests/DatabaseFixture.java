package tests;

import datasource.Database;
import domain.model.AreaOfInterest;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.UUID;

/** Own data only; no dependency on the random rows in db/seed.sql. */
final class DatabaseFixture implements AutoCloseable {
    final UUID respondent = UUID.randomUUID();
    final UUID application = UUID.randomUUID();
    final UUID otherApplication = UUID.randomUUID();
    final UUID session = UUID.randomUUID();
    final UUID speed = UUID.randomUUID();
    final UUID road = UUID.randomUUID();
    final UUID otherAoi = UUID.randomUUID();
    final UUID blink = UUID.randomUUID();
    final UUID boundary = UUID.randomUUID();
    final UUID inside = UUID.randomUUID();
    final UUID roadPoint = UUID.randomUUID();
    final UUID outside = UUID.randomUUID();
    final UUID event1 = UUID.randomUUID();
    final UUID event2 = UUID.randomUUID();
    final String suffix = session.toString();
    final String appName = "KT4_TEST_" + suffix;
    final LocalDateTime date = LocalDateTime.of(2026, 1, 1, 12, 0);
    int joyCategory, fearCategory, happy, anxiety;
    private boolean cleaned;

    static DatabaseFixture create() throws SQLException {
        DatabaseFixture f = new DatabaseFixture();
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                execute(c, "insert into respondent (id, age, gender, vision_correction) values (?, 21, 'F', 'none')", f.respondent);
                execute(c, "insert into vr_application (id, name, version) values (?, ?, '1.0')", f.application, f.appName);
                execute(c, "insert into vr_application (id, name, version) values (?, ?, '1.0')", f.otherApplication, f.appName + "_other");
                f.insertAoi(c, f.speed, "Speed", 100, 300, 100, 300, f.application);
                f.insertAoi(c, f.road, "Road", 300, 900, 100, 600, f.application);
                f.insertAoi(c, f.otherAoi, "Foreign", 0, 1000, 0, 1000, f.otherApplication);
                execute(c, "insert into test_session (id, respondent_id, application_id, session_date) values (?, ?, ?, ?)",
                        f.session, f.respondent, f.application, f.date);

                f.joyCategory = identity(c, "insert into emotion_category (name) values (?) returning id", "KT4_JOY_" + f.suffix);
                f.fearCategory = identity(c, "insert into emotion_category (name) values (?) returning id", "KT4_FEAR_" + f.suffix);
                f.happy = identity(c, "insert into emotion (name, category_id) values (?, ?) returning id", "KT4_HAPPY_" + f.suffix, f.joyCategory);
                f.anxiety = identity(c, "insert into emotion (name, category_id) values (?, ?) returning id", "KT4_ANXIETY_" + f.suffix, f.fearCategory);
                f.insertGaze(c, f.blink, 150, 150, 0, "0 seconds", f.session);
                f.insertGaze(c, f.boundary, 300, 200, 3, "0.1 seconds", f.session);
                f.insertGaze(c, f.inside, 150, 150, 4, "0.2 seconds", f.session);
                f.insertGaze(c, f.roadPoint, 600, 300, 5, "0.3 seconds", f.session);
                f.insertGaze(c, f.outside, 999, 999, 3, "0.4 seconds", f.session);
                f.insertEvent(c, f.event1, f.happy, 0.5, "1 seconds");
                f.insertEvent(c, f.event2, f.anxiety, 0.9, "3 seconds");
                c.commit();
                return f;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }

    private void insertAoi(Connection c, UUID id, String name, int xmin, int xmax, int ymin, int ymax,
                           UUID app) throws SQLException {
        execute(c, "insert into area_of_interest (id,name,x_min,x_max,y_min,y_max,application_id) values (?,?,?,?,?,?,?)",
                id, name, xmin, xmax, ymin, ymax, app);
    }

    void insertGaze(Connection c, UUID id, int x, int y, double pupil, String time, UUID sessionId) throws SQLException {
        execute(c, "insert into gaze_point (id,point_x,point_y,pupil_size,session_id,exact_time) values (?,?,?,?,?,cast(? as interval))",
                id, x, y, pupil, sessionId, time);
    }

    void insertEvent(Connection c, UUID id, int emotion, double intensity, String time) throws SQLException {
        execute(c, "insert into facial_expression_event (id,emotion_id,intensity,session_id,exact_time) values (?,?,?,?,cast(? as interval))",
                id, emotion, intensity, session, time);
    }

    AreaOfInterest foreignAoi() {
        return new AreaOfInterest(otherAoi, "Foreign", 0, 1000, 0, 1000);
    }

    static PreparedStatement prepare(Connection connection, String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
            return statement;
        } catch (SQLException | RuntimeException e) {
            try { statement.close(); } catch (SQLException close) { e.addSuppressed(close); }
            throw e;
        }
    }

    static int execute(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement st = prepare(connection, sql, parameters)) { return st.executeUpdate(); }
    }

    static int identity(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement st = prepare(connection, sql, parameters); ResultSet rs = st.executeQuery()) {
            if (!rs.next()) throw new SQLException("Expected one returned row");
            return rs.getInt(1);
        }
    }

    int count(String table) throws SQLException {
        // Only these two hard-coded table names are permitted.
        if (!"gaze_point".equals(table) && !"facial_expression_event".equals(table)) {
            throw new IllegalArgumentException("Unexpected table");
        }
        try (Connection c = Database.getConnection()) {
            return identity(c, "select count(*) from " + table + " where session_id = ?", session);
        }
    }

    @Override
    public void close() throws SQLException {
        if (cleaned) return;
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                execute(c, "delete from test_session where id = ?", session);
                // Verify actual ON DELETE CASCADE, not a manual delete of telemetry.
                if (identity(c, "select count(*) from gaze_point where session_id = ?", session) != 0
                        || identity(c, "select count(*) from facial_expression_event where session_id = ?", session) != 0) {
                    throw new SQLException("Expected cascade deletion of telemetry");
                }
                execute(c, "delete from area_of_interest where id in (?,?,?)", speed, road, otherAoi);
                execute(c, "delete from vr_application where id in (?,?)", application, otherApplication);
                execute(c, "delete from respondent where id = ?", respondent);
                execute(c, "delete from emotion where id in (?,?)", happy, anxiety);
                execute(c, "delete from emotion_category where id in (?,?)", joyCategory, fearCategory);
                c.commit();
                cleaned = true;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }
}
