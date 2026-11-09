package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CommunityNewsDao {
    private final JdbcTemplate jdbcTemplate;

    public CommunityNewsDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CommunityNews> findActiveNews() {
        String sql = """
                SELECT id, title, summary, category, source_name,
                       source_url, published_at
                FROM community_news
                WHERE is_active = TRUE
                ORDER BY published_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp publishedAt = rs.getTimestamp("published_at");

            return new CommunityNews(
                    rs.getLong("id"),
                    rs.getString("title"),
                    rs.getString("summary"),
                    rs.getString("category"),
                    rs.getString("source_name"),
                    rs.getString("source_url"),
                    publishedAt != null ? publishedAt.toLocalDateTime() : null
            );
        });
    }
}