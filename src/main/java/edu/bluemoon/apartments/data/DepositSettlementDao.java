package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class DepositSettlementDao {
    private final JdbcTemplate jdbcTemplate;

    public DepositSettlementDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Finds terminated leases that have an approved move-out inspection
     * and do not already have a settlement.
     */
    public List<EligibleDepositSettlement> findEligibleLeases() {
        String sql = """
                SELECT l.id AS lease_id,
                       l.resident_id,
                       CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                       u.email AS resident_email,
                       l.apartment_id,
                       a.unit_number,
                       l.start_date,
                       l.end_date,
                       l.security_deposit,
                       (
                           SELECT MAX(i.approved_at)
                           FROM apartment_move_out_inspections i
                           WHERE i.lease_id = l.id
                             AND i.status = 'approved'
                       ) AS inspection_approved_at
                FROM leases l
                JOIN users u ON u.id = l.resident_id
                JOIN apartments a ON a.id = l.apartment_id
                WHERE LOWER(l.status) = 'terminated'
                  AND EXISTS (
                      SELECT 1
                      FROM apartment_move_out_inspections i
                      WHERE i.lease_id = l.id
                        AND i.status = 'approved'
                  )
                  AND NOT EXISTS (
                      SELECT 1
                      FROM lease_security_deposit_settlements s
                      WHERE s.lease_id = l.id
                  )
                ORDER BY l.end_date DESC, u.last_name, u.first_name
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp approvedAt = rs.getTimestamp("inspection_approved_at");

            return new EligibleDepositSettlement(
                    rs.getLong("lease_id"),
                    rs.getLong("resident_id"),
                    rs.getString("resident_name"),
                    rs.getString("resident_email"),
                    rs.getLong("apartment_id"),
                    rs.getString("unit_number"),
                    rs.getDate("start_date").toLocalDate(),
                    rs.getDate("end_date").toLocalDate(),
                    rs.getBigDecimal("security_deposit"),
                    approvedAt == null ? null : approvedAt.toLocalDateTime()
            );
        });
    }

    /**
     * Creates a draft only if the lease is terminated, its move-out
     * inspection is approved, and it has no existing settlement.
     */
    @Transactional
    public int createDraft(long leaseId, Long adminId) {
        String sql = """
                INSERT INTO lease_security_deposit_settlements (
                    lease_id,
                    resident_id,
                    apartment_id,
                    deposit_amount,
                    deductions_amount,
                    refund_amount,
                    amount_due,
                    deduction_notes,
                    status,
                    created_by_admin_id
                )
                SELECT l.id,
                       l.resident_id,
                       l.apartment_id,
                       l.security_deposit,
                       0,
                       l.security_deposit,
                       0,
                       NULL,
                       'draft',
                       ?
                FROM leases l
                WHERE l.id = ?
                  AND LOWER(l.status) = 'terminated'
                  AND EXISTS (
                      SELECT 1
                      FROM apartment_move_out_inspections i
                      WHERE i.lease_id = l.id
                        AND i.status = 'approved'
                  )
                  AND NOT EXISTS (
                      SELECT 1
                      FROM lease_security_deposit_settlements s
                      WHERE s.lease_id = l.id
                  )
                """;

        return jdbcTemplate.update(sql, adminId, leaseId);
    }

    /**
     * Lists all settlements, including drafts, approved settlements,
     * and refunds recorded as paid.
     */
    public List<DepositSettlementRecord> findAllSettlements() {
        String sql = """
                SELECT s.id,
                       s.lease_id,
                       CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                       u.email AS resident_email,
                       a.unit_number,
                       l.start_date AS lease_start_date,
                       l.end_date AS lease_end_date,
                       s.deposit_amount,
                       s.deductions_amount,
                       s.refund_amount,
                       s.amount_due,
                       s.deduction_notes,
                       s.status,
                       s.created_at,
                       s.approved_at,
                       s.refund_reference,
                       s.refund_recorded_at
                FROM lease_security_deposit_settlements s
                JOIN leases l ON l.id = s.lease_id
                JOIN users u ON u.id = s.resident_id
                JOIN apartments a ON a.id = s.apartment_id
                ORDER BY s.created_at DESC, s.id DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp approvedAt = rs.getTimestamp("approved_at");
            Timestamp refundRecordedAt = rs.getTimestamp("refund_recorded_at");

            return new DepositSettlementRecord(
                    rs.getLong("id"),
                    rs.getLong("lease_id"),
                    rs.getString("resident_name"),
                    rs.getString("resident_email"),
                    rs.getString("unit_number"),
                    rs.getDate("lease_start_date").toLocalDate(),
                    rs.getDate("lease_end_date").toLocalDate(),
                    rs.getBigDecimal("deposit_amount"),
                    rs.getBigDecimal("deductions_amount"),
                    rs.getBigDecimal("refund_amount"),
                    rs.getBigDecimal("amount_due"),
                    rs.getString("deduction_notes"),
                    rs.getString("status"),
                    rs.getTimestamp("created_at").toLocalDateTime(),
                    approvedAt == null ? null : approvedAt.toLocalDateTime(),
                    rs.getString("refund_reference"),
                    refundRecordedAt == null
                            ? null
                            : refundRecordedAt.toLocalDateTime()
            );
        });
    }

    public Optional<DepositSettlementRecord> findSettlementById(long settlementId) {
        return findAllSettlements().stream()
                .filter(settlement -> settlement.id() == settlementId)
                .findFirst();
    }

    /**
     * Updates deduction details on a draft and calculates any refund
     * or remaining amount due.
     */
    @Transactional
    public int updateDraft(
            long settlementId,
            BigDecimal deductionsAmount,
            String deductionNotes
    ) {
        if (deductionsAmount == null || deductionsAmount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Deductions must be zero or greater."
            );
        }

        BigDecimal depositAmount = jdbcTemplate.query(
                """
                SELECT deposit_amount
                FROM lease_security_deposit_settlements
                WHERE id = ?
                  AND status = 'draft'
                """,
                rs -> rs.next() ? rs.getBigDecimal("deposit_amount") : null,
                settlementId
        );

        if (depositAmount == null) {
            return 0;
        }

        BigDecimal refundAmount = depositAmount.subtract(deductionsAmount);
        BigDecimal amountDue = BigDecimal.ZERO;

        if (refundAmount.signum() < 0) {
            amountDue = refundAmount.abs();
            refundAmount = BigDecimal.ZERO;
        }

        String sql = """
                UPDATE lease_security_deposit_settlements
                SET deductions_amount = ?,
                    refund_amount = ?,
                    amount_due = ?,
                    deduction_notes = ?
                WHERE id = ?
                  AND status = 'draft'
                """;

        return jdbcTemplate.update(
                sql,
                deductionsAmount,
                refundAmount,
                amountDue,
                deductionNotes,
                settlementId
        );
    }

    /**
     * Approves a draft settlement. This does not issue a payment.
     */
    public int approveDraft(long settlementId, Long adminId) {
        String sql = """
                UPDATE lease_security_deposit_settlements
                SET status = 'approved',
                    approved_by_admin_id = ?,
                    approved_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'draft'
                """;

        return jdbcTemplate.update(sql, adminId, settlementId);
    }

    /**
     * Records a refund that has already been paid outside the application.
     */
    public int recordRefund(
            long settlementId,
            String refundReference,
            Long adminId
    ) {
        if (refundReference == null || refundReference.isBlank()) {
            throw new IllegalArgumentException(
                    "Enter the refund payment reference."
            );
        }

        String sql = """
                UPDATE lease_security_deposit_settlements
                SET status = 'refunded',
                    refund_reference = ?,
                    refund_recorded_by_admin_id = ?,
                    refund_recorded_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'approved'
                  AND refund_amount > 0
                """;

        return jdbcTemplate.update(
                sql,
                refundReference.trim(),
                adminId,
                settlementId
        );
    }
}