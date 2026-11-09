package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CommunityNewsManagementDao {
    private final JdbcTemplate jdbcTemplate;

    public CommunityNewsManagementDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public CommunityNewsSummary getSummary() {
        String sql = """
                SELECT COUNT(*) AS news_records,
                       COALESCE(SUM(
                           CASE WHEN is_active = TRUE THEN 1 ELSE 0 END
                       ), 0) AS active_news,
                       COALESCE(SUM(
                           CASE WHEN is_active = FALSE THEN 1 ELSE 0 END
                       ), 0) AS hidden_news
                FROM community_news
                """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) ->
                new CommunityNewsSummary(
                        rs.getLong("news_records"),
                        rs.getLong("active_news"),
                        rs.getLong("hidden_news")
                ));
    }

    public List<CommunityNewsRecord> findRecentNews() {
        String sql = """
                SELECT id,
                       title,
                       summary,
                       category,
                       source_name,
                       source_url,
                       is_active,
                       published_at,
                       CASE WHEN image_data IS NULL THEN FALSE ELSE TRUE END AS has_image
                FROM community_news
                ORDER BY created_at DESC, id DESC
                LIMIT 500
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp publishedAt = rs.getTimestamp("published_at");

            return new CommunityNewsRecord(
                    rs.getLong("id"),
                    rs.getString("title"),
                    rs.getString("summary"),
                    rs.getString("category"),
                    rs.getString("source_name"),
                    rs.getString("source_url"),
                    rs.getBoolean("is_active"),
                    publishedAt == null ? null : publishedAt.toLocalDateTime(),
                    rs.getBoolean("has_image")
            );
        });
    }

    public Optional<CommunityNewsRecord> findById(long newsId) {
        String sql = """
                SELECT id,
                       title,
                       summary,
                       category,
                       source_name,
                       source_url,
                       is_active,
                       published_at,
                       CASE WHEN image_data IS NULL THEN FALSE ELSE TRUE END AS has_image
                FROM community_news
                WHERE id = ?
                """;

        List<CommunityNewsRecord> records = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp publishedAt = rs.getTimestamp("published_at");

                    return new CommunityNewsRecord(
                            rs.getLong("id"),
                            rs.getString("title"),
                            rs.getString("summary"),
                            rs.getString("category"),
                            rs.getString("source_name"),
                            rs.getString("source_url"),
                            rs.getBoolean("is_active"),
                            publishedAt == null ? null : publishedAt.toLocalDateTime(),
                            rs.getBoolean("has_image")
                    );
                },
                newsId);

        return records.stream().findFirst();
    }

    public Optional<CommunityNewsImage> findImage(long newsId) {
        String sql = """
                SELECT image_data, image_content_type
                FROM community_news
                WHERE id = ?
                  AND image_data IS NOT NULL
                """;

        List<CommunityNewsImage> images = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new CommunityNewsImage(
                        rs.getBytes("image_data"),
                        rs.getString("image_content_type")
                ),
                newsId);

        return images.stream().findFirst();
    }

    public void create(
            String title,
            String summary,
            String category,
            String sourceName,
            String sourceUrl,
            boolean active,
            byte[] imageData,
            String imageContentType) {
        String sql = """
                INSERT INTO community_news (
                    title,
                    summary,
                    category,
                    source_name,
                    source_url,
                    is_active,
                    image_data,
                    image_content_type
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                title,
                summary,
                category,
                sourceName,
                sourceUrl,
                active,
                imageData,
                imageContentType);
    }

    public int update(
            long newsId,
            String title,
            String summary,
            String category,
            String sourceName,
            String sourceUrl,
            boolean active,
            byte[] imageData,
            String imageContentType,
            boolean replaceImage) {
        if (replaceImage) {
            String sql = """
                    UPDATE community_news
                    SET title = ?,
                        summary = ?,
                        category = ?,
                        source_name = ?,
                        source_url = ?,
                        is_active = ?,
                        image_data = ?,
                        image_content_type = ?
                    WHERE id = ?
                    """;

            return jdbcTemplate.update(
                    sql,
                    title,
                    summary,
                    category,
                    sourceName,
                    sourceUrl,
                    active,
                    imageData,
                    imageContentType,
                    newsId);
        }

        String sql = """
                UPDATE community_news
                SET title = ?,
                    summary = ?,
                    category = ?,
                    source_name = ?,
                    source_url = ?,
                    is_active = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                title,
                summary,
                category,
                sourceName,
                sourceUrl,
                active,
                newsId);
    }

    public boolean exists(long newsId) {
        String sql = """
                SELECT COUNT(*)
                FROM community_news
                WHERE id = ?
                """;

        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, newsId);
        return count != null && count > 0;
    }
}