package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MaintenanceRequestDao {
    private final JdbcTemplate jdbcTemplate;

    public MaintenanceRequestDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<MaintenanceRequest> findForResident(long residentId) {
        String sql = """
                SELECT id, request_number, resident_id, apartment_id,
                       category, location_detail, description, urgency, status,
                       technician_name, scheduled_start, scheduled_end,
                       created_at, updated_at
                FROM maintenance_requests
                WHERE resident_id = ?
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new MaintenanceRequest(
                        rs.getLong("id"),
                        rs.getString("request_number"),
                        rs.getLong("resident_id"),
                        rs.getLong("apartment_id"),
                        rs.getString("category"),
                        rs.getString("location_detail"),
                        rs.getString("description"),
                        rs.getString("urgency"),
                        rs.getString("status"),
                        rs.getString("technician_name"),
                        rs.getObject(
                                "scheduled_start",
                                java.time.LocalDateTime.class),
                        rs.getObject(
                                "scheduled_end",
                                java.time.LocalDateTime.class),
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        rs.getTimestamp("updated_at").toLocalDateTime()),
                residentId);
    }

    public void createForResident(
            long residentId,
            String category,
            String locationDetail,
            String description,
            String urgency) {

        String requestNumber = "BM-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        String sql = """
                INSERT INTO maintenance_requests (
                    request_number, resident_id, apartment_id, category,
                    location_detail, description, urgency, status,
                    created_at, updated_at
                )
                SELECT ?, id, apartment_id, ?, ?, ?, ?, 'Submitted',
                       CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                FROM users
                WHERE id = ?
                  AND apartment_id IS NOT NULL
                """;

        int rowsInserted = jdbcTemplate.update(
                sql,
                requestNumber,
                category,
                locationDetail,
                description,
                urgency,
                residentId);

        if (rowsInserted == 0) {
            throw new IllegalStateException(
                    "No apartment is assigned to this resident.");
        }
    }

    @Transactional
    public boolean reopenForResident(long residentId, long requestId) {
        String updateSql = """
                UPDATE maintenance_requests
                SET status = 'Submitted',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND resident_id = ?
                  AND LOWER(status) IN ('completed', 'done', 'resolved')
                """;

        int rowsUpdated = jdbcTemplate.update(
                updateSql,
                requestId,
                residentId);

        if (rowsUpdated == 0) {
            return false;
        }

        String historySql = """
                INSERT INTO maintenance_updates (
                    request_id, status, message, created_at
                )
                VALUES (?, 'Submitted',
                        'Resident reopened this maintenance request.',
                        CURRENT_TIMESTAMP)
                """;

        jdbcTemplate.update(historySql, requestId);
        return true;
    }
}