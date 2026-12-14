package datasource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class ConnectionCheck {
    private ConnectionCheck() {
    }

    public static void main(String[] args) {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("select current_database()");
             ResultSet rs = statement.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("No database name returned");
            }
            System.out.println("Connected to database: " + rs.getString(1));
        } catch (SQLException | RuntimeException e) {
            System.err.println("Database connection failed: " + e.getMessage());
            System.exit(1);
        }
    }
}
