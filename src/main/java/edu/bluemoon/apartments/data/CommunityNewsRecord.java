package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record CommunityNewsRecord(
        long id,
        String title,
        String summary,
        String category,
        String sourceName,
        String sourceUrl,
        boolean active,
        LocalDateTime publishedAt,
        boolean hasImage
) {
}