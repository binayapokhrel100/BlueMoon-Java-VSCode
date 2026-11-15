package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResidentRememberTokenDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentRememberTokenDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void create(
            String selector,
            long userId,
            String validatorHash,
            LocalDateTime expiresAt) {

        jdbcTemplate.update(
                """
                INSERT INTO resident_remember_tokens (
                    selector, user_id, validator_hash, expires_at, created_at
                )
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """,
                selector,
                userId,
                validatorHash,
                Timestamp.valueOf(expiresAt));
    }

    public Optional<ResidentRememberToken> findUsableBySelector(
            String selector) {

        List<ResidentRememberToken> tokens = jdbcTemplate.query(
                """
                SELECT selector, user_id, validator_hash, expires_at
                FROM resident_remember_tokens
                WHERE selector = ?
                  AND expires_at > CURRENT_TIMESTAMP
                """,
                (rs, rowNum) -> new ResidentRememberToken(
                        rs.getString("selector"),
                        rs.getLong("user_id"),
                        rs.getString("validator_hash").trim(),
                        rs.getTimestamp("expires_at").toLocalDateTime()),
                selector);

        return tokens.stream().findFirst();
    }

    public void updateLastUsed(String selector) {
        jdbcTemplate.update(
                """
                UPDATE resident_remember_tokens
                SET last_used_at = CURRENT_TIMESTAMP
                WHERE selector = ?
                """,
                selector);
    }

    public void deleteBySelector(String selector) {
        jdbcTemplate.update(
                """
                DELETE FROM resident_remember_tokens
                WHERE selector = ?
                """,
                selector);
    }

    public void deleteAllForUser(long userId) {
        jdbcTemplate.update(
                """
                DELETE FROM resident_remember_tokens
                WHERE user_id = ?
                """,
                userId);
    }
}