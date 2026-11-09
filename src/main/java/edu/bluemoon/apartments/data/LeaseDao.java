package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LeaseDao {
    private final JdbcTemplate jdbcTemplate;

    public LeaseDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Lease> findActiveForResident(long residentId) {
        String sql = """
                SELECT id, resident_id, apartment_id, start_date, end_date,
                       monthly_rent, security_deposit, status
                FROM leases
                WHERE resident_id = ?
                  AND status = 'active'
                ORDER BY start_date DESC
                LIMIT 1
                """;

        List<Lease> leases = jdbcTemplate.query(sql, (rs, rowNum) -> new Lease(
                rs.getLong("id"),
                rs.getLong("resident_id"),
                rs.getLong("apartment_id"),
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(),
                rs.getBigDecimal("monthly_rent"),
                rs.getBigDecimal("security_deposit"),
                rs.getString("status")),
                residentId);

        return leases.stream().findFirst();
    }

    public void closeActiveForTransfer(
            long residentId,
            LocalDate transferDate) {
        String sql = """
                UPDATE leases
                SET status = 'transferred',
                    end_date = ?
                WHERE resident_id = ?
                  AND status = 'active'
                """;

        int updatedRows = jdbcTemplate.update(
                sql,
                java.sql.Date.valueOf(transferDate),
                residentId);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The resident's active lease could not be updated for the transfer.");
        }
    }

    public void terminateActiveLease(long leaseId) {
        String sql = """
                UPDATE leases
                SET status = 'terminated'
                WHERE id = ?
                  AND status = 'active'
                """;

        int updatedRows = jdbcTemplate.update(sql, leaseId);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The resident's active lease could not be terminated.");
        }
    }

    public void createForResident(
            long residentId,
            long apartmentId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal securityDeposit) {
        String rentSql = "SELECT monthly_rent FROM apartments WHERE id = ?";

        BigDecimal monthlyRent = jdbcTemplate.queryForObject(
                rentSql,
                BigDecimal.class,
                apartmentId);

        if (monthlyRent == null) {
            throw new IllegalStateException("The apartment rent could not be found.");
        }

        String sql = """
                INSERT INTO leases (
                    resident_id,
                    apartment_id,
                    start_date,
                    end_date,
                    monthly_rent,
                    security_deposit,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'active')
                """;

        jdbcTemplate.update(
                sql,
                residentId,
                apartmentId,
                java.sql.Date.valueOf(startDate),
                java.sql.Date.valueOf(endDate),
                monthlyRent,
                securityDeposit);
    }

    public int extendActiveLease(long leaseId, LocalDate newEndDate) {
        String sql = """
                UPDATE leases
                SET end_date = ?
                WHERE id = ?
                  AND status = 'active'
                """;

        return jdbcTemplate.update(
                sql,
                java.sql.Date.valueOf(newEndDate),
                leaseId);
    }

    public void recordRenewalHistory(
            long leaseId,
            long residentId,
            LocalDate previousEndDate,
            LocalDate newEndDate,
            String renewalNotes,
            Long renewedByAdminId) {
        String sql = """
                INSERT INTO lease_renewal_history (
                    lease_id,
                    resident_id,
                    previous_end_date,
                    new_end_date,
                    renewal_notes,
                    renewed_by_admin_id
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                leaseId,
                residentId,
                java.sql.Date.valueOf(previousEndDate),
                java.sql.Date.valueOf(newEndDate),
                renewalNotes,
                renewedByAdminId);
    }

    public Optional<Lease> findActiveById(long leaseId) {
        String sql = """
                SELECT id, resident_id, apartment_id, start_date, end_date,
                       monthly_rent, security_deposit, status
                FROM leases
                WHERE id = ?
                  AND status = 'active'
                """;

        List<Lease> leases = jdbcTemplate.query(sql, (rs, rowNum) -> new Lease(
                rs.getLong("id"),
                rs.getLong("resident_id"),
                rs.getLong("apartment_id"),
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(),
                rs.getBigDecimal("monthly_rent"),
                rs.getBigDecimal("security_deposit"),
                rs.getString("status")), leaseId);

        return leases.stream().findFirst();
    }

    public List<LeaseRenewalOption> findActiveLeasesForRenewal() {
        String sql = """
                SELECT l.id AS lease_id,
                       l.resident_id,
                       CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                       u.email AS resident_email,
                       a.unit_number,
                       l.start_date,
                       l.end_date,
                       l.monthly_rent,
                       l.security_deposit
                FROM leases l
                JOIN users u ON u.id = l.resident_id
                JOIN apartments a ON a.id = l.apartment_id
                WHERE LOWER(l.status) = 'active'
                  AND u.is_active = TRUE
                ORDER BY l.end_date, u.last_name, u.first_name
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new LeaseRenewalOption(
                rs.getLong("lease_id"),
                rs.getLong("resident_id"),
                rs.getString("resident_name"),
                rs.getString("resident_email"),
                rs.getString("unit_number"),
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(),
                rs.getBigDecimal("monthly_rent"),
                rs.getBigDecimal("security_deposit")));
    }

    public List<LeaseRenewalHistoryEntry> findRenewalHistory() {
        String sql = """
                SELECT CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                       a.unit_number,
                       h.previous_end_date,
                       h.new_end_date,
                       h.renewal_notes,
                       h.created_at
                FROM lease_renewal_history h
                JOIN leases l ON l.id = h.lease_id
                JOIN users u ON u.id = h.resident_id
                JOIN apartments a ON a.id = l.apartment_id
                ORDER BY h.created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new LeaseRenewalHistoryEntry(
                rs.getString("resident_name"),
                rs.getString("unit_number"),
                rs.getDate("previous_end_date").toLocalDate(),
                rs.getDate("new_end_date").toLocalDate(),
                rs.getString("renewal_notes"),
                rs.getTimestamp("created_at").toLocalDateTime()));
    }
}