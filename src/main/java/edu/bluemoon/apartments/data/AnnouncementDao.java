package edu.bluemoon.apartments.data;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnnouncementDao {
    private final JdbcTemplate jdbcTemplate;

    public AnnouncementDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Announcement> findPublished() {
        String sql = """
                SELECT id, title, message, category, priority, published_at
                FROM announcements
                WHERE is_published = TRUE
                  AND (expires_at IS NULL OR expires_at > CURRENT_TIMESTAMP)
                ORDER BY published_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new Announcement(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getString("message"),
                        rs.getString("category"),
                        rs.getString("priority"),
                        rs.getTimestamp("published_at").toLocalDateTime()
                )
        );
    }
}