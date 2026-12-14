package datasource.mapper;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.math.RoundingMode;

/** Reads elapsed seconds projected by extract(epoch from exact_time). */
public final class DurationMapper {
    private DurationMapper() {
    }

    public static Duration toDomain(ResultSet rs) throws SQLException {
        BigDecimal seconds = rs.getBigDecimal("exact_time_seconds");
        if (seconds == null || seconds.signum() < 0) {
            throw new SQLException("Invalid elapsed time");
        }
        // PostgreSQL intervals may contain calendar months, unlike Duration.
        if (rs.getLong("exact_time_years") != 0 || rs.getLong("exact_time_months") != 0) {
            throw new SQLException("Elapsed time must not contain calendar months");
        }
        try {
            BigDecimal whole = seconds.setScale(0, RoundingMode.DOWN);
            long nanos = seconds.subtract(whole).movePointRight(9).longValueExact();
            return Duration.ofSeconds(whole.longValueExact(), nanos);
        } catch (ArithmeticException e) {
            throw new SQLException("Elapsed time cannot be represented as Duration", e);
        }
    }
}
