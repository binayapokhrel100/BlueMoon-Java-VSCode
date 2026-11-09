package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PaymentDao {
    private final JdbcTemplate jdbcTemplate;

    public PaymentDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Payment> findForResident(long residentId) {
        String sql = """
                SELECT id,
                       amount,
                       COALESCE(processing_fee, 0) AS processing_fee,
                       payment_month,
                       payment_method,
                       status,
                       confirmation_number,
                       paid_at
                FROM payments
                WHERE resident_id = ?
                ORDER BY paid_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp paidAtTimestamp = rs.getTimestamp("paid_at");

            return new Payment(
                    rs.getLong("id"),
                    rs.getBigDecimal("amount"),
                    rs.getBigDecimal("processing_fee"),
                    rs.getDate("payment_month").toLocalDate(),
                    rs.getString("payment_method"),
                    rs.getString("status"),
                    rs.getString("confirmation_number"),
                    paidAtTimestamp == null
                            ? null
                            : paidAtTimestamp.toLocalDateTime());
        }, residentId);
    }

    /**
     * Keeps existing callers working when they do not provide a fee.
     */
    public void recordDemoPayment(
            long residentId,
            long leaseId,
            BigDecimal amount,
            String maskedPaymentMethod,
            String confirmationNumber,
            LocalDate paymentMonth) {
        recordDemoPayment(
                residentId,
                leaseId,
                amount,
                BigDecimal.ZERO,
                maskedPaymentMethod,
                confirmationNumber,
                paymentMonth);
    }

    /**
     * Saves the bill payment and processing fee separately.
     */
    public void recordDemoPayment(
            long residentId,
            long leaseId,
            BigDecimal amount,
            BigDecimal processingFee,
            String maskedPaymentMethod,
            String confirmationNumber,
            LocalDate paymentMonth) {
        BigDecimal savedProcessingFee = processingFee == null
                ? BigDecimal.ZERO
                : processingFee;

        String sql = """
                INSERT INTO payments (
                    resident_id,
                    lease_id,
                    amount,
                    processing_fee,
                    payment_month,
                    payment_method,
                    status,
                    confirmation_number,
                    paid_at
                )
                VALUES (?, ?, ?, ?, ?, ?, 'confirmed', ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                residentId,
                leaseId,
                amount,
                savedProcessingFee,
                Date.valueOf(paymentMonth),
                "DEMO " + maskedPaymentMethod,
                confirmationNumber,
                Timestamp.valueOf(LocalDateTime.now()));
    }

    @Transactional
    public void setDemoAutopay(long residentId, boolean enabled) {
        int updated = jdbcTemplate.update(
                """
                UPDATE resident_autopay_settings
                SET enabled = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE resident_id = ?
                """,
                enabled,
                residentId);

        if (updated == 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO resident_autopay_settings (resident_id, enabled)
                    VALUES (?, ?)
                    """,
                    residentId,
                    enabled);
        }
    }

    public boolean isDemoAutopayEnabled(long residentId) {
        List<Boolean> values = jdbcTemplate.query(
                """
                SELECT enabled
                FROM resident_autopay_settings
                WHERE resident_id = ?
                """,
                (rs, rowNum) -> rs.getBoolean("enabled"),
                residentId);

        return !values.isEmpty() && values.get(0);
    }
}