package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record CommunityNews(
        long id,
        String title,
        String summary,
        String category,
        String sourceName,
        String sourceUrl,
        LocalDateTime publishedAt
) {
}