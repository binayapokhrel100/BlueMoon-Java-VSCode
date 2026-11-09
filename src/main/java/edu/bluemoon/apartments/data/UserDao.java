package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserDao {
    private final JdbcTemplate jdbcTemplate;

    public UserDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<ResidentAccount> findByEmail(String email) {
        String sql = """
                SELECT id, first_name, last_name, email, password_hash,
                       phone, role, is_active, apartment_id
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        List<ResidentAccount> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentAccount(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("phone"),
                        rs.getString("role"),
                        rs.getBoolean("is_active"),
                        rs.getObject("apartment_id", Long.class)
                ),
                email
        );

        return results.stream().findFirst();
    }

    /**
     * Finds an active administrator account by matching both the email and
     * employee ID to the same administrator profile.
     */
    public Optional<ResidentAccount> findAdminByEmailAndEmployeeId(
            String email,
            String employeeId
    ) {
        String sql = """
                SELECT u.id, u.first_name, u.last_name, u.email,
                       u.password_hash, u.phone, u.role, u.is_active,
                       u.apartment_id
                FROM users u
                JOIN admin_employee_profiles p ON p.user_id = u.id
                WHERE LOWER(u.email) = LOWER(?)
                  AND UPPER(p.employee_id) = UPPER(?)
                  AND LOWER(u.role) IN ('admin', 'super_admin')
                """;

        List<ResidentAccount> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentAccount(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("phone"),
                        rs.getString("role"),
                        rs.getBoolean("is_active"),
                        rs.getObject("apartment_id", Long.class)
                ),
                email,
                employeeId
        );

        return results.stream().findFirst();
    }

    public Optional<ResidentAccount> findById(long userId) {
        String sql = """
                SELECT id, first_name, last_name, email, password_hash,
                       phone, role, is_active, apartment_id
                FROM users
                WHERE id = ?
                """;

        List<ResidentAccount> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentAccount(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("phone"),
                        rs.getString("role"),
                        rs.getBoolean("is_active"),
                        rs.getObject("apartment_id", Long.class)
                ),
                userId
        );

        return results.stream().findFirst();
    }

    public boolean updatePasswordHash(long userId, String passwordHash) {
        return jdbcTemplate.update(
                """
                UPDATE users
                SET password_hash = ?
                WHERE id = ? AND is_active = TRUE
                """,
                passwordHash,
                userId
        ) == 1;
    }
}