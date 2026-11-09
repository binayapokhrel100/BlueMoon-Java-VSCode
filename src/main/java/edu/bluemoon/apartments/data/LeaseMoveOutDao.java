package edu.bluemoon.apartments.data;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LeaseMoveOutDao {
    private final JdbcTemplate jdbcTemplate;

    public LeaseMoveOutDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<LeaseMoveOutRecord> findActiveLeases() {
        String sql = """
                SELECT l.id AS lease_id,
                       l.resident_id,
                       l.apartment_id,
                       u.first_name,
                       u.last_name,
                       u.email,
                       a.unit_number,
                       l.start_date,
                       l.end_date,
                       l.monthly_rent,
                       l.security_deposit
                FROM leases l
                JOIN users u ON u.id = l.resident_id
                JOIN apartments a ON a.id = l.apartment_id
                WHERE LOWER(l.status) = 'active'
                  AND LOWER(u.role) = 'resident'
                  AND u.is_active = TRUE
                ORDER BY u.last_name, u.first_name
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new LeaseMoveOutRecord(
                rs.getLong("lease_id"),
                rs.getLong("resident_id"),
                rs.getLong("apartment_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getString("unit_number"),
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(),
                rs.getBigDecimal("monthly_rent"),
                rs.getBigDecimal("security_deposit")
        ));
    }

    public Optional<LeaseMoveOutRecord> findActiveLease(long leaseId) {
        return findActiveLeases().stream()
                .filter(lease -> lease.leaseId() == leaseId)
                .findFirst();
    }

    public void recordMoveOut(
            LeaseMoveOutRecord lease,
            long adminId,
            String reason,
            java.time.LocalDate moveOutDate
    ) {
        String sql = """
                INSERT INTO lease_move_outs (
                    lease_id,
                    resident_id,
                    apartment_id,
                    admin_id,
                    reason,
                    move_out_date
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                lease.leaseId(),
                lease.residentId(),
                lease.apartmentId(),
                adminId,
                reason,
                Date.valueOf(moveOutDate)
        );
    }

    public boolean deactivateResident(long residentId) {
        String sql = """
                UPDATE users
                SET is_active = FALSE
                WHERE id = ?
                  AND LOWER(role) = 'resident'
                  AND is_active = TRUE
                """;

        return jdbcTemplate.update(sql, residentId) == 1;
    }
}