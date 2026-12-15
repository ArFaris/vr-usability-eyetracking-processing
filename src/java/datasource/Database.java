package datasource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        Path path = java.nio.file.Paths.get(System.getProperty("db.env", ".env"));
        DatabaseConfig config = DatabaseConfig.load(path);
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC driver missing: put postgresql-*.jar into lib/", e);
        }
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }
}
