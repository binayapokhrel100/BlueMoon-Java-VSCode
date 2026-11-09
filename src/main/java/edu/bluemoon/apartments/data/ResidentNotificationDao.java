package edu.bluemoon.apartments.data;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResidentNotificationDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentNotificationDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ResidentNotification> findForResident(long residentId) {
        String sql = """
                SELECT id,
                       title,
                       message,
                       notification_type,
                       is_read,
                       is_alert,
                       created_at
                FROM notifications
                WHERE user_id = ?
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");

            return new ResidentNotification(
                    rs.getLong("id"),
                    rs.getString("title"),
                    rs.getString("message"),
                    rs.getString("notification_type"),
                    rs.getBoolean("is_read"),
                    rs.getBoolean("is_alert"),
                    createdAt == null ? null : createdAt.toLocalDateTime());
        }, residentId);
    }

    public void addForResident(
            long residentId,
            String title,
            String message,
            String type,
            boolean alert) {
        String sql = """
                INSERT INTO notifications (
                    user_id,
                    title,
                    message,
                    notification_type,
                    is_alert
                )
                SELECT ?, ?, ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM notifications
                    WHERE user_id = ?
                      AND message = ?
                      AND notification_type = ?
                )
                """;

        jdbcTemplate.update(
                sql,
                residentId,
                truncate(title, 255),
                truncate(message, 1000),
                type,
                alert,
                residentId,
                truncate(message, 1000),
                type);
    }

    public void broadcastToActiveResidents(
            String title,
            String message,
            String type,
            boolean alert) {
        String sql = """
                INSERT INTO notifications (
                    user_id,
                    title,
                    message,
                    notification_type,
                    is_alert
                )
                SELECT u.id, ?, ?, ?, ?
                FROM users u
                WHERE LOWER(u.role) = 'resident'
                  AND u.is_active = TRUE
                """;

        jdbcTemplate.update(
                sql,
                truncate(title, 255),
                truncate(message, 1000),
                type,
                alert);
    }

    public void addMaintenanceUpdate(
            long requestId,
            String status,
            String note) {
        String sql = """
                INSERT INTO notifications (
                    user_id,
                    title,
                    message,
                    notification_type,
                    is_alert
                )
                SELECT m.resident_id,
                       'Maintenance request updated',
                       CONCAT(
                           'Request ',
                           m.request_number,
                           ' is now ',
                           ?,
                           '. ',
                           ?
                       ),
                       'maintenance',
                       TRUE
                FROM maintenance_requests m
                WHERE m.id = ?
                """;

        jdbcTemplate.update(
                sql,
                status,
                truncate(note, 850),
                requestId);
    }

    public int createUpcomingRentReminders(LocalDate dueDate) {
        String title = "Rent due soon — " + dueDate;

        String sql = """
                INSERT INTO notifications (
                    user_id,
                    title,
                    message,
                    notification_type,
                    is_alert
                )
                SELECT DISTINCT
                       u.id,
                       ?,
                       CONCAT(
                           'Your monthly rent is due on ',
                           CAST(? AS VARCHAR),
                           '. Please submit your payment by the due date.'
                       ),
                       'payment_due',
                       TRUE
                FROM users u
                JOIN leases l ON l.resident_id = u.id
                WHERE LOWER(u.role) = 'resident'
                  AND u.is_active = TRUE
                  AND LOWER(l.status) = 'active'
                  AND l.start_date <= ?
                  AND l.end_date >= ?
                  AND COALESCE((
                      SELECT SUM(p.amount)
                      FROM payments p
                      WHERE p.resident_id = u.id
                        AND (p.lease_id = l.id OR p.lease_id IS NULL)
                        AND p.payment_month = ?
                        AND LOWER(p.status) IN (
                            'confirmed',
                            'demo_confirmed',
                            'paid',
                            'succeeded'
                        )
                  ), 0) < l.monthly_rent
                  AND NOT EXISTS (
                      SELECT 1
                      FROM notifications n
                      WHERE n.user_id = u.id
                        AND n.title = ?
                        AND n.notification_type = 'payment_due'
                  )
                """;

        Date dueDateSql = Date.valueOf(dueDate);

        return jdbcTemplate.update(
                sql,
                title,
                dueDateSql,
                dueDateSql,
                dueDateSql,
                Date.valueOf(dueDate.withDayOfMonth(1)),
                title);
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }
}