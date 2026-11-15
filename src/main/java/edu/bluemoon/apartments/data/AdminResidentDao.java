package edu.bluemoon.apartments.data;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AdminResidentDao {
    private final JdbcTemplate jdbcTemplate;

    public AdminResidentDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AdminResident> findAllResidents() {
        String sql = """
                SELECT u.id, u.first_name, u.last_name, u.email, u.phone,
                       a.unit_number, u.is_active
                FROM users u
                LEFT JOIN apartments a ON a.id = u.apartment_id
                WHERE LOWER(u.role) = 'resident'
                ORDER BY u.last_name, u.first_name
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new AdminResident(
                rs.getLong("id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("unit_number"),
                rs.getBoolean("is_active")));
    }

    public Optional<ResidentEditRecord> findResidentForEdit(long residentId) {
        String sql = """
                SELECT u.id, u.first_name, u.last_name, u.email, u.phone,
                       u.apartment_id, a.unit_number, u.is_active
                FROM users u
                LEFT JOIN apartments a ON a.id = u.apartment_id
                WHERE u.id = ?
                  AND LOWER(u.role) = 'resident'
                """;

        List<ResidentEditRecord> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentEditRecord(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getObject("apartment_id", Long.class),
                        rs.getString("unit_number"),
                        rs.getBoolean("is_active")),
                residentId);

        return results.stream().findFirst();
    }

    public boolean updateResidentDetails(
            long residentId,
            String firstName,
            String lastName,
            String email,
            String phone,
            boolean active) {
        String sql = """
                UPDATE users
                SET first_name = ?,
                    last_name = ?,
                    email = ?,
                    phone = ?,
                    is_active = ?
                WHERE id = ?
                  AND LOWER(role) = 'resident'
                """;

        int updatedRows = jdbcTemplate.update(
                sql,
                firstName,
                lastName,
                email,
                phone,
                active,
                residentId);

        return updatedRows == 1;
    }

    public boolean updateResidentApartment(
            long residentId,
            long apartmentId) {
        String sql = """
                UPDATE users
                SET apartment_id = ?
                WHERE id = ?
                  AND LOWER(role) = 'resident'
                """;

        int updatedRows = jdbcTemplate.update(
                sql,
                apartmentId,
                residentId);

        return updatedRows == 1;
    }

    public long createResident(
            String firstName,
            String lastName,
            String email,
            String passwordHash,
            String phone,
            long apartmentId) {
        String sql = """
                INSERT INTO users (
                    first_name, last_name, email, password_hash, phone,
                    role, is_active, apartment_id, created_at
                )
                VALUES (?, ?, ?, ?, ?, 'resident', FALSE, ?, CURRENT_TIMESTAMP)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        PreparedStatementCreator statementCreator = connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setString(3, email);
            statement.setString(4, passwordHash);
            statement.setString(5, phone);
            statement.setLong(6, apartmentId);
            return statement;
        };

        jdbcTemplate.update(statementCreator, keyHolder);

        Map<String, Object> generatedKeys = keyHolder.getKeys();
        Object generatedIdValue = generatedKeys == null
                ? null
                : generatedKeys.get("ID");

        if (!(generatedIdValue instanceof Number)) {
            throw new IllegalStateException(
                    "The resident account could not be created.");
        }

        return ((Number) generatedIdValue).longValue();
    }
}