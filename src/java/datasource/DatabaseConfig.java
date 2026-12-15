package datasource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/** Reads simple KEY=value settings from a local UTF-8 .env file. */
public final class DatabaseConfig {
    private final String url;
    private final String user;
    private final String password;

    private DatabaseConfig(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static DatabaseConfig load(Path path) throws SQLException {
        Map<String, String> values = new HashMap<>();
        try {
            int lineNumber = 0;
            for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                lineNumber++;
                String line = raw.replaceFirst("^\uFEFF", "").trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring(7).trim();
                }
                int separator = line.indexOf('=');
                if (separator <= 0) {
                    throw new SQLException("Invalid .env line " + lineNumber);
                }
                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();
                if (value.startsWith("\"") || value.startsWith("'")) {
                    char quote = value.charAt(0);
                    int end = value.lastIndexOf(quote);
                    if (end == 0 || (!value.substring(end + 1).trim().isEmpty()
                            && !value.substring(end + 1).trim().startsWith("#"))) {
                        throw new SQLException("Invalid quoted .env value at line " + lineNumber);
                    }
                    value = value.substring(1, end);
                } else {
                    // An unquoted '#' within a value is literal; whitespace before '#' starts a comment.
                    value = value.replaceFirst("\\s+#.*$", "").trim();
                }
                values.put(key, value);
            }
        } catch (IOException ex) {
            throw new SQLException("Cannot read .env: " + path.toAbsolutePath(), ex);
        }
        String url = require(values, "DB_URL", false);
        String user = require(values, "DB_USER", false);
        String password = require(values, "DB_PASSWORD", true);
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new SQLException("DB_URL must be a PostgreSQL JDBC URL");
        }
        return new DatabaseConfig(url, user, password);
    }

    private static String require(Map<String, String> values, String key, boolean allowEmpty) throws SQLException {
        String value = values.get(key);
        if (value == null || (!allowEmpty && value.trim().isEmpty())) {
            throw new SQLException("Missing database setting: " + key);
        }
        return value;
    }

    public String getUrl() { return url; }
    public String getUser() { return user; }
    public String getPassword() { return password; }
}
