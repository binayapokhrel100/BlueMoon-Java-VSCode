package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminPaymentDao {
    private static final int MAX_RECENT_RECORDS = 200;

    private final JdbcTemplate jdbcTemplate;

    public AdminPaymentDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminPaymentSummary findSummary(
            LocalDateTime monthStart,
            LocalDateTime nextMonthStart
    ) {
        String sql = """
                SELECT COUNT(*) AS all_payment_records,
                       COALESCE(
                           SUM(
                               CASE
                                   WHEN LOWER(status) = 'confirmed' THEN 1
                                   ELSE 0
                               END
                           ),
                           0
                       ) AS confirmed_payments,
                       COALESCE(
                           SUM(
                               CASE
                                   WHEN LOWER(status) = 'confirmed' THEN amount
                                   ELSE 0
                               END
                           ),
                           0
                       ) AS confirmed_total,
                       COALESCE(
                           SUM(
                               CASE
                                   WHEN LOWER(status) = 'confirmed'
                                        AND paid_at >= ?
                                        AND paid_at < ?
                                   THEN amount
                                   ELSE 0
                               END
                           ),
                           0
                       ) AS collected_this_month
                FROM payments
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> new AdminPaymentSummary(
                        rs.getLong("all_payment_records"),
                        rs.getLong("confirmed_payments"),
                        rs.getBigDecimal("confirmed_total"),
                        rs.getBigDecimal("collected_this_month")
                ),
                monthStart,
                nextMonthStart
        );
    }

    public List<AdminPaymentRecord> findRecentPayments() {
        String sql = """
                SELECT p.id AS payment_id,
                       CONCAT(u.first_name, ' ', u.last_name) AS resident_name,
                       u.email AS resident_email,
                       p.amount,
                       p.payment_month,
                       p.payment_method,
                       p.status,
                       p.confirmation_number,
                       p.paid_at
                FROM payments p
                JOIN users u ON u.id = p.resident_id
                WHERE LOWER(u.role) = 'resident'
                ORDER BY p.paid_at DESC, p.id DESC
                LIMIT ?
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new AdminPaymentRecord(
                        rs.getLong("payment_id"),
                        rs.getString("resident_name"),
                        rs.getString("resident_email"),
                        rs.getBigDecimal("amount"),
                        rs.getDate("payment_month").toLocalDate(),
                        rs.getString("payment_method"),
                        rs.getString("status"),
                        rs.getString("confirmation_number"),
                        rs.getTimestamp("paid_at").toLocalDateTime()
                ),
                MAX_RECENT_RECORDS
        );
    }
}