package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResidentAccessCodeDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentAccessCodeDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void revokeUnusedCodes(long userId, String purpose) {
        jdbcTemplate.update(
                """
                        UPDATE resident_access_codes
                        SET used_at = CURRENT_TIMESTAMP
                        WHERE user_id = ?
                          AND purpose = ?
                          AND used_at IS NULL
                        """,
                userId,
                purpose);
    }

    public void createCode(
            long userId,
            String codeHash,
            String purpose,
            int expiresInMinutes,
            Long adminId) {
        jdbcTemplate.update(
                """
                        INSERT INTO resident_access_codes (
                            user_id, code_hash, purpose, expires_at, created_by_admin_id
                        )
                        VALUES (
                            ?, ?, ?,
                            CURRENT_TIMESTAMP + (? * INTERVAL '1 minute'),
                            ?
                        )
                        """,
                userId,
                codeHash,
                purpose,
                expiresInMinutes,
                adminId);
    }

    public Optional<ResidentAccessCode> findUsableCodeForUpdate(
            String email,
            String purpose) {
        String sql = """
                SELECT c.id, c.user_id, c.code_hash, c.purpose,
                       c.expires_at, c.failed_attempts
                FROM resident_access_codes c
                JOIN users u ON u.id = c.user_id
                WHERE LOWER(u.email) = LOWER(?)
                  AND LOWER(u.role) = 'resident'
                  AND c.purpose = ?
                  AND c.used_at IS NULL
                  AND c.expires_at > CURRENT_TIMESTAMP
                  AND c.failed_attempts < 5
                ORDER BY c.created_at DESC
                LIMIT 1
                FOR UPDATE OF c
                """;

        List<ResidentAccessCode> codes = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ResidentAccessCode(
                        rs.getLong("id"),
                        rs.getLong("user_id"),
                        rs.getString("code_hash").trim(),
                        rs.getString("purpose"),
                        rs.getTimestamp("expires_at").toLocalDateTime(),
                        rs.getInt("failed_attempts")),
                email,
                purpose);

        return codes.stream().findFirst();
    }

    public void recordFailedAttempt(long codeId) {
        jdbcTemplate.update(
                """
                        UPDATE resident_access_codes
                        SET failed_attempts = failed_attempts + 1,
                            used_at = CASE
                                WHEN failed_attempts + 1 >= 5
                                    THEN CURRENT_TIMESTAMP
                                ELSE used_at
                            END
                        WHERE id = ?
                          AND used_at IS NULL
                        """,
                codeId);
    }

    public void markCodeUsed(long codeId) {
        jdbcTemplate.update(
                """
                        UPDATE resident_access_codes
                        SET used_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                          AND used_at IS NULL
                        """,
                codeId);
    }

    public boolean updateResidentPassword(
            long userId,
            String passwordHash,
            String purpose) {
        String sql = """
                UPDATE users
                SET password_hash = ?,
                    is_active = CASE
                        WHEN ? = 'ACTIVATION' THEN TRUE
                        ELSE is_active
                    END
                WHERE id = ?
                  AND LOWER(role) = 'resident'
                """;

        return jdbcTemplate.update(
                sql,
                passwordHash,
                purpose,
                userId) == 1;
    }
}