package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MaintenanceManagementDao {
    private final JdbcTemplate jdbcTemplate;

    public MaintenanceSummary getSummary() {
        String sql = """
                SELECT COUNT(*) AS all_requests,
                       COALESCE(SUM(
                           CASE
                               WHEN LOWER(COALESCE(status, '')) NOT IN
                                    ('completed', 'cancelled', 'closed')
                               THEN 1
                               ELSE 0
                           END
                       ), 0) AS open_requests,
                       COALESCE(SUM(
                           CASE
                               WHEN LOWER(COALESCE(status, '')) = 'completed'
                               THEN 1
                               ELSE 0
                           END
                       ), 0) AS completed_requests
                FROM maintenance_requests
                """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new MaintenanceSummary(
                rs.getLong("all_requests"),
                rs.getLong("open_requests"),
                rs.getLong("completed_requests")));
    }

    public MaintenanceManagementDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<MaintenanceManagementRequest> findRecentRequests() {
        String sql = """
                SELECT m.id,
                       m.request_number,
                       CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                       a.unit_number,
                       m.category,
                       m.location_detail,
                       m.description,
                       m.urgency,
                       m.status,
                       m.technician_name,
                       m.scheduled_start,
                       m.scheduled_end,
                       m.created_at
                FROM maintenance_requests m
                JOIN users u ON u.id = m.resident_id
                JOIN apartments a ON a.id = m.apartment_id
                ORDER BY m.created_at DESC, m.id DESC
                LIMIT 200
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new MaintenanceManagementRequest(
                rs.getLong("id"),
                rs.getString("request_number"),
                rs.getString("resident_name"),
                rs.getString("unit_number"),
                rs.getString("category"),
                rs.getString("location_detail"),
                rs.getString("description"),
                rs.getString("urgency"),
                rs.getString("status"),
                rs.getString("technician_name"),
                toLocalDateTime(rs.getTimestamp("scheduled_start")),
                toLocalDateTime(rs.getTimestamp("scheduled_end")),
                toLocalDateTime(rs.getTimestamp("created_at"))));
    }

    public List<MaintenanceUpdateEntry> findUpdatesForRequest(long requestId) {
        String sql = """
                SELECT status, message, created_at
                FROM maintenance_updates
                WHERE request_id = ?
                ORDER BY created_at DESC, id DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new MaintenanceUpdateEntry(
                rs.getString("status"),
                rs.getString("message"),
                toLocalDateTime(rs.getTimestamp("created_at"))), requestId);
    }

    public int updateRequest(
            long requestId,
            String status,
            String technicianName,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd) {
        String sql = """
                UPDATE maintenance_requests
                SET status = ?,
                    technician_name = ?,
                    scheduled_start = ?,
                    scheduled_end = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                status,
                blankToNull(technicianName),
                toTimestamp(scheduledStart),
                toTimestamp(scheduledEnd),
                requestId);
    }

    public void addUpdateHistory(
            long requestId,
            String status,
            String message) {
        String sql = """
                INSERT INTO maintenance_updates (
                    request_id,
                    status,
                    message
                )
                VALUES (?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                requestId,
                status,
                message.trim());
    }

    public boolean requestExists(long requestId) {
        String sql = """
                SELECT COUNT(*)
                FROM maintenance_requests
                WHERE id = ?
                """;

        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, requestId);
        return count != null && count > 0;
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private Timestamp toTimestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}