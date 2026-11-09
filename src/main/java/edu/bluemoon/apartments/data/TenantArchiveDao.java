package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TenantArchiveDao {
    private final JdbcTemplate jdbcTemplate;

    public TenantArchiveDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<TenantArchiveCandidate> findEligibleResidents() {
        String sql = """
                SELECT u.id AS resident_id,
                       u.first_name,
                       u.last_name,
                       u.email,
                       u.apartment_id,
                       a.unit_number
                FROM users u
                LEFT JOIN apartments a ON a.id = u.apartment_id
                WHERE LOWER(u.role) = 'resident'
                  AND u.is_active = TRUE
                  AND NOT EXISTS (
                      SELECT 1
                      FROM leases l
                      WHERE l.resident_id = u.id
                        AND LOWER(l.status) = 'active'
                  )
                ORDER BY u.last_name, u.first_name
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new TenantArchiveCandidate(
                rs.getLong("resident_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getObject("apartment_id", Long.class),
                rs.getString("unit_number")));
    }

    public Optional<TenantArchiveCandidate> findEligibleResident(long residentId) {
        return findEligibleResidents().stream()
                .filter(candidate -> candidate.residentId() == residentId)
                .findFirst();
    }

    public void recordArchive(
            TenantArchiveCandidate resident,
            long adminId,
            String reason) {
        String sql = """
                INSERT INTO tenant_archive_events (
                    resident_id,
                    admin_id,
                    reason
                )
                VALUES (?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                resident.residentId(),
                adminId,
                reason);
    }

    public boolean deactivateAndUnassignResident(long residentId) {
        String sql = """
                UPDATE users
                SET is_active = FALSE,
                    apartment_id = NULL
                WHERE id = ?
                  AND LOWER(role) = 'resident'
                  AND is_active = TRUE
                  AND NOT EXISTS (
                      SELECT 1
                      FROM leases l
                      WHERE l.resident_id = users.id
                        AND LOWER(l.status) = 'active'
                  )
                """;

        return jdbcTemplate.update(sql, residentId) == 1;
    }

    public List<TenantArchiveActivity> findRecentArchives() {
        String sql = """
                SELECT e.id,
                       u.first_name,
                       u.last_name,
                       u.email,
                       e.reason,
                       e.archived_at
                FROM tenant_archive_events e
                JOIN users u ON u.id = e.resident_id
                ORDER BY e.archived_at DESC
                LIMIT 10
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            java.sql.Timestamp archivedAt = rs.getTimestamp("archived_at");

            return new TenantArchiveActivity(
                    rs.getLong("id"),
                    rs.getString("first_name") + " " + rs.getString("last_name"),
                    rs.getString("email"),
                    rs.getString("reason"),
                    archivedAt != null ? archivedAt.toLocalDateTime() : null);
        });
    }
}