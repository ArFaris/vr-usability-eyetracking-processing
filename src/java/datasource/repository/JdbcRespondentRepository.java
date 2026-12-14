package datasource.repository;

import datasource.Database;
import datasource.mapper.RespondentMapper;
import domain.model.Respondent;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcRespondentRepository {
    private static final String SELECT = "select id, age, gender, vision_correction from respondent";

    public List<Respondent> findAll() throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findAll(connection);
        }
    }

    List<Respondent> findAll(Connection connection) throws SQLException {
        return JdbcQueries.list(connection, SELECT + " order by id", RespondentMapper::toDomain);
    }

    public Optional<Respondent> findById(UUID id) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return findById(connection, id);
        }
    }

    Optional<Respondent> findById(Connection connection, UUID id) throws SQLException {
        return JdbcQueries.one(connection, SELECT + " where id = ?", RespondentMapper::toDomain, id);
    }
}
