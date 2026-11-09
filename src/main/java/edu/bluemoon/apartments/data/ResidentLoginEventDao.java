package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResidentLoginEventDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentLoginEventDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ResidentLoginEvent> findRecentForResident(long residentId) {
        String sql = """
                SELECT id, event_type, success, device_name, browser_name,
                       location_label, created_at
                FROM login_events
                WHERE user_id = ?
                ORDER BY created_at DESC
                LIMIT 5
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");

            return new ResidentLoginEvent(
                    rs.getLong("id"),
                    rs.getString("event_type"),
                    rs.getBoolean("success"),
                    rs.getString("device_name"),
                    rs.getString("browser_name"),
                    rs.getString("location_label"),
                    createdAt != null ? createdAt.toLocalDateTime() : null);
        }, residentId);
    }

    public void recordSuccessfulLogin(
            long userId,
            String deviceName,
            String browserName,
            String ipAddress,
            String userAgent) {
        jdbcTemplate.update(
                """
                        INSERT INTO login_events (
                            user_id, event_type, success, device_name,
                            browser_name, ip_address, location_label, user_agent
                        ) VALUES (?, 'login_success', TRUE, ?, ?, ?, 'Location unavailable', ?)
                        """,
                userId,
                deviceName,
                browserName,
                ipAddress,
                userAgent);
    }
}