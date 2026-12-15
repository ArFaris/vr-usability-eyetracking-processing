package tests;

import datasource.DatabaseConfig;
import datasource.mapper.*;
import domain.model.*;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.ResultSet;
import java.time.*;
import java.util.*;

final class MapperTests {
    private static void writeUtf8(Path file, String text) throws java.io.IOException {
        Files.write(file, text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private MapperTests() {}

    private static ResultSet row(Map<String, Object> values) {
        return (ResultSet) Proxy.newProxyInstance(MapperTests.class.getClassLoader(),
                new Class<?>[]{ResultSet.class}, (obj, method, args) -> {
                    Object value = values.get((String) args[0]);
                    switch (method.getName()) {
                        case "getObject": case "getString": case "getBigDecimal": return value;
                        case "getInt": return ((Number) value).intValue();
                        case "getLong": return ((Number) value).longValue();
                        case "getDouble": return ((Number) value).doubleValue();
                        default: throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    private static Map<String, Object> timeRow(String seconds) {
        Map<String, Object> values = new HashMap<>();
        values.put("exact_time_seconds", new BigDecimal(seconds));
        values.put("exact_time_years", 0);
        values.put("exact_time_months", 0);
        return values;
    }

    static void run(TestSuite suite) {
        suite.block("Маппинг JDBC (подставной ResultSet, без PostgreSQL)");
        UUID id = DomainTests.id(999);
        suite.check("J01", "UUID и interval с микросекундами", java.util.Arrays.asList(id, Duration.ofSeconds(599, 900001000), true), () -> {
            Map<String, Object> row = timeRow("599.900001");
            row.put("id", id); row.put("point_x", 100); row.put("point_y", 200); row.put("pupil_size", 0.0);
            GazePoint p = GazePointMapper.toDomain(row(row), null);
            return java.util.Arrays.asList(p.getId(), p.getExactTime(), p.isBlink());
        });
        suite.check("J02", "отрицательное время отклоняется", "SQLException", () ->
                TestSuite.exceptionType(() -> DurationMapper.toDomain(row(timeRow("-0.1")))));
        suite.check("J03", "календарный месяц не является elapsed duration", "SQLException", () -> {
            Map<String, Object> row = timeRow("2592000"); row.put("exact_time_months", 1);
            return TestSuite.exceptionType(() -> DurationMapper.toDomain(row(row)));
        });
        suite.check("J04", "местное время timestamp", DomainTests.DATE, () ->
                TestSessionMapper.toDomain(row(TestSuite.map("id", id, "session_date", DomainTests.DATE)),
                        DomainTests.session().getRespondent(), DomainTests.session().getApplication()).getSessionDate());
        suite.check("J05", "целочисленные идентификаторы эмоции и категории", java.util.Arrays.asList(92, 42), () -> {
            EmotionCategory c = EmotionCategoryMapper.toDomain(row(TestSuite.map("id", 42, "name", "Fear")));
            Emotion emotion = EmotionMapper.toDomain(row(TestSuite.map("id", 92, "name", "Anxiety")), c);
            return java.util.Arrays.asList(emotion.getId(), emotion.getCategory().getId());
        });
        suite.check("J06", "AOI: UUID и геометрические границы", java.util.Arrays.asList(id, true), () -> {
            AreaOfInterest aoi = AreaOfInterestMapper.toDomain(row(TestSuite.map("id", id, "name", "Road",
                    "x_min", 0, "x_max", 10, "y_min", 0, "y_max", 10)));
            return java.util.Arrays.asList(aoi.getId(), aoi.containsPoint(10, 10));
        });
        suite.check("J07", "событие: UUID, elapsed, intensity, emotion ID", java.util.Arrays.asList(id, Duration.ofMillis(250), 0.75, 81), () -> {
            Map<String, Object> row = timeRow("0.25"); row.put("id", id); row.put("intensity", 0.75);
            FacialExpressionEvent event = FacialExpressionEventMapper.toDomain(row(row), DomainTests.HAPPY);
            return java.util.Arrays.asList(event.getId(), event.getExactTime(), event.getIntensity(), event.getEmotion().getId());
        });

        suite.block("Конфигурация .env");
        suite.check("C01", "UTF-8, кавычки, # и = в пароле", true, () -> {
            Path temp = Files.createTempFile("kt4-config-", ".env");
            try {
                writeUtf8(temp, "# comment\nDB_URL=jdbc:postgresql://localhost/demo\nDB_USER=demo\n"
                        + "DB_PASSWORD=\"test#value=1\" # comment\n");
                DatabaseConfig config = DatabaseConfig.load(temp);
                return config.getUrl().equals("jdbc:postgresql://localhost/demo")
                        && config.getUser().equals("demo") && config.getPassword().equals("test#value=1");
            } finally { Files.deleteIfExists(temp); }
        });
        suite.check("C02", "пропущенный обязательный параметр", "SQLException", () -> {
            Path temp = Files.createTempFile("kt4-config-", ".env");
            try {
                writeUtf8(temp, "DB_USER=demo\n");
                return TestSuite.exceptionType(() -> DatabaseConfig.load(temp));
            } finally { Files.deleteIfExists(temp); }
        });
        suite.check("C03", "не PostgreSQL URL", "SQLException", () -> {
            Path temp = Files.createTempFile("kt4-config-", ".env");
            try {
                writeUtf8(temp, "DB_USER=demo\nDB_PASSWORD=test\nDB_URL=jdbc:sqlite:test\n");
                return TestSuite.exceptionType(() -> DatabaseConfig.load(temp));
            } finally { Files.deleteIfExists(temp); }
        });
    }
}
