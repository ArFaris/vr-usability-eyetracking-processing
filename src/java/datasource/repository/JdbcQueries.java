package datasource.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Shared JDBC mechanics, not business logic. */
final class JdbcQueries {
    private JdbcQueries() {
    }

    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    static <T> List<T> list(Connection connection, String sql, RowMapper<T> mapper,
                            Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
                return rows;
            }
        }
    }

    static <T> Optional<T> one(Connection connection, String sql, RowMapper<T> mapper,
                               Object... parameters) throws SQLException {
        List<T> rows = list(connection, sql, mapper, parameters);
        if (rows.size() > 1) {
            throw new SQLException("Expected at most one row, got " + rows.size());
        }
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    static <T> T require(Optional<T> value, String message) throws SQLException {
        if (!value.isPresent()) {
            throw new SQLException(message);
        }
        return value.get();
    }
}
