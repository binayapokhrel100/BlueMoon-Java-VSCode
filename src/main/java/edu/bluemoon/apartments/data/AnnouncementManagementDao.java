package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnnouncementManagementDao {
    private final JdbcTemplate jdbcTemplate;

    public AnnouncementManagementDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AnnouncementSummary getSummary() {
        String sql = """
                SELECT COUNT(*) AS all_announcements,
                       COALESCE(SUM(
                           CASE
                               WHEN is_published = TRUE
                                AND (expires_at IS NULL
                                     OR expires_at > CURRENT_TIMESTAMP)
                               THEN 1
                               ELSE 0
                           END
                       ), 0) AS published_now,
                       COALESCE(SUM(
                           CASE WHEN is_published = FALSE THEN 1 ELSE 0 END
                       ), 0) AS drafts
                FROM announcements
                """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) ->
                new AnnouncementSummary(
                        rs.getLong("all_announcements"),
                        rs.getLong("published_now"),
                        rs.getLong("drafts")
                ));
    }

    public List<AnnouncementRecord> findRecentAnnouncements() {
        String sql = """
                SELECT id,
                       title,
                       message,
                       category,
                       priority,
                       is_published,
                       published_at,
                       expires_at
                FROM announcements
                ORDER BY created_at DESC, id DESC
                LIMIT 500
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new AnnouncementRecord(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getString("message"),
                        rs.getString("category"),
                        rs.getString("priority"),
                        rs.getBoolean("is_published"),
                        toLocalDateTime(rs.getTimestamp("published_at")),
                        toLocalDateTime(rs.getTimestamp("expires_at"))
                ));
    }

    public Optional<AnnouncementRecord> findById(long announcementId) {
        String sql = """
                SELECT id,
                       title,
                       message,
                       category,
                       priority,
                       is_published,
                       published_at,
                       expires_at
                FROM announcements
                WHERE id = ?
                """;

        List<AnnouncementRecord> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new AnnouncementRecord(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getString("message"),
                        rs.getString("category"),
                        rs.getString("priority"),
                        rs.getBoolean("is_published"),
                        toLocalDateTime(rs.getTimestamp("published_at")),
                        toLocalDateTime(rs.getTimestamp("expires_at"))
                ),
                announcementId);

        return results.stream().findFirst();
    }

    public void create(
            String title,
            String message,
            String category,
            String priority,
            boolean published,
            LocalDate expirationDate) {
        String sql = """
                INSERT INTO announcements (
                    title,
                    message,
                    category,
                    priority,
                    is_published,
                    published_at,
                    expires_at
                )
                VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?)
                """;

        jdbcTemplate.update(
                sql,
                title,
                message,
                category,
                priority,
                published,
                expirationTimestamp(expirationDate));
    }

    public int update(
            long announcementId,
            String title,
            String message,
            String category,
            String priority,
            boolean published,
            LocalDate expirationDate) {
        String sql = """
                UPDATE announcements
                SET title = ?,
                    message = ?,
                    category = ?,
                    priority = ?,
                    expires_at = ?,
                    published_at = CASE
                        WHEN ? = TRUE AND is_published = FALSE
                        THEN CURRENT_TIMESTAMP
                        ELSE published_at
                    END,
                    is_published = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                title,
                message,
                category,
                priority,
                expirationTimestamp(expirationDate),
                published,
                published,
                announcementId);
    }

    private Timestamp expirationTimestamp(LocalDate date) {
        if (date == null) {
            return null;
        }

        // Store the start of the following day so the chosen date remains visible
        // through the end of that calendar day.
        return Timestamp.valueOf(date.plusDays(1).atStartOfDay());
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}