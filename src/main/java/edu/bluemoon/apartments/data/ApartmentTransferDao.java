package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ApartmentTransferDao {
        private final JdbcTemplate jdbcTemplate;

        public ApartmentTransferDao(JdbcTemplate jdbcTemplate) {
                this.jdbcTemplate = jdbcTemplate;
        }

        public List<ApartmentTransferCandidate> findTransferCandidates() {
                String sql = """
                                SELECT l.id AS lease_id,
                                       u.id AS resident_id,
                                       CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                                       u.email AS resident_email,
                                       a.id AS apartment_id,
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
                                ORDER BY u.last_name, u.first_name
                                """;

                return jdbcTemplate.query(sql, (rs, rowNum) -> new ApartmentTransferCandidate(
                                rs.getLong("lease_id"),
                                rs.getLong("resident_id"),
                                rs.getString("resident_name"),
                                rs.getString("resident_email"),
                                rs.getLong("apartment_id"),
                                rs.getString("unit_number"),
                                rs.getDate("start_date").toLocalDate(),
                                rs.getDate("end_date").toLocalDate(),
                                rs.getBigDecimal("monthly_rent"),
                                rs.getBigDecimal("security_deposit")));
        }

        public void markDestinationOccupied(long apartmentId) {
                String sql = """
                                UPDATE apartments
                                SET is_occupied = TRUE
                                WHERE id = ?
                                  AND is_occupied = FALSE
                                """;

                if (jdbcTemplate.update(sql, apartmentId) != 1) {
                        throw new IllegalStateException(
                                        "The selected apartment is no longer available.");
                }
        }

        public void markPreviousApartmentAvailable(long apartmentId) {
                String sql = """
                                UPDATE apartments
                                SET is_occupied = FALSE
                                WHERE id = ?
                                  AND is_occupied = TRUE
                                """;

                if (jdbcTemplate.update(sql, apartmentId) != 1) {
                        throw new IllegalStateException(
                                        "The resident's current apartment could not be released.");
                }
        }

        public void closeCurrentLease(long leaseId, LocalDate transferDate) {
                String sql = """
                                UPDATE leases
                                SET status = 'transferred',
                                    end_date = ?
                                WHERE id = ?
                                  AND status = 'active'
                                """;

                if (jdbcTemplate.update(
                                sql,
                                java.sql.Date.valueOf(transferDate),
                                leaseId) != 1) {
                        throw new IllegalStateException(
                                        "The resident's active lease could not be transferred.");
                }
        }

        public long createNewLease(
                        long residentId,
                        long apartmentId,
                        LocalDate startDate,
                        LocalDate endDate,
                        BigDecimal monthlyRent,
                        BigDecimal securityDeposit) {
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

                KeyHolder keyHolder = new GeneratedKeyHolder();

                PreparedStatementCreator statementCreator = connection -> {
                        PreparedStatement statement = connection.prepareStatement(
                                        sql,
                                        Statement.RETURN_GENERATED_KEYS);
                        statement.setLong(1, residentId);
                        statement.setLong(2, apartmentId);
                        statement.setDate(3, java.sql.Date.valueOf(startDate));
                        statement.setDate(4, java.sql.Date.valueOf(endDate));
                        statement.setBigDecimal(5, monthlyRent);
                        statement.setBigDecimal(6, securityDeposit);
                        return statement;
                };

                jdbcTemplate.update(statementCreator, keyHolder);

                if (keyHolder.getKey() == null) {
                        throw new IllegalStateException(
                                        "The new lease could not be created.");
                }

                return keyHolder.getKey().longValue();
        }

        public void updateResidentApartment(long residentId, long apartmentId) {
                String sql = """
                                UPDATE users
                                SET apartment_id = ?
                                WHERE id = ?
                                  AND LOWER(role) = 'resident'
                                  AND is_active = TRUE
                                """;

                if (jdbcTemplate.update(sql, apartmentId, residentId) != 1) {
                        throw new IllegalStateException(
                                        "The resident's apartment assignment could not be updated.");
                }
        }

        public void recordTransfer(
                        long residentId,
                        long previousLeaseId,
                        long newLeaseId,
                        long previousApartmentId,
                        long newApartmentId,
                        LocalDate transferDate,
                        LocalDate newLeaseStartDate,
                        LocalDate originalLeaseEndDate,
                        BigDecimal monthlyRent,
                        BigDecimal securityDeposit,
                        String reason,
                        Long adminId) {
                String sql = """
                                INSERT INTO apartment_transfer_history (
                                    resident_id,
                                    previous_lease_id,
                                    new_lease_id,
                                    previous_apartment_id,
                                    new_apartment_id,
                                    transfer_date,
                                    lease_start_date,
                                    lease_end_date,
                                    monthly_rent,
                                    security_deposit,
                                    reason,
                                    transferred_by_admin_id
                                )
                                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                                """;

                jdbcTemplate.update(
                                sql,
                                residentId,
                                previousLeaseId,
                                newLeaseId,
                                previousApartmentId,
                                newApartmentId,
                                java.sql.Date.valueOf(transferDate),
                                java.sql.Date.valueOf(newLeaseStartDate),
                                java.sql.Date.valueOf(originalLeaseEndDate),
                                monthlyRent,
                                securityDeposit,
                                reason,
                                adminId);
        }

        public List<ApartmentTransferHistoryEntry> findTransferHistory() {
                String sql = """
                                SELECT CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                                       previous_apartment.unit_number AS previous_unit_number,
                                       new_apartment.unit_number AS new_unit_number,
                                       h.transfer_date,
                                       h.lease_end_date,
                                       h.monthly_rent,
                                       h.reason,
                                       h.created_at
                                FROM apartment_transfer_history h
                                JOIN users u ON u.id = h.resident_id
                                JOIN apartments previous_apartment
                                  ON previous_apartment.id = h.previous_apartment_id
                                JOIN apartments new_apartment
                                  ON new_apartment.id = h.new_apartment_id
                                ORDER BY h.created_at DESC
                                """;

                return jdbcTemplate.query(sql, (rs, rowNum) -> new ApartmentTransferHistoryEntry(
                                rs.getString("resident_name"),
                                rs.getString("previous_unit_number"),
                                rs.getString("new_unit_number"),
                                rs.getDate("transfer_date").toLocalDate(),
                                rs.getDate("lease_end_date").toLocalDate(),
                                rs.getBigDecimal("monthly_rent"),
                                rs.getString("reason"),
                                rs.getTimestamp("created_at").toLocalDateTime()));
        }
}