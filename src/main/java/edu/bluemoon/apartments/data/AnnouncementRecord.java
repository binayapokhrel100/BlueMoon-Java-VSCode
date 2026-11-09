package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record AnnouncementRecord(
        long id,
        String title,
        String message,
        String category,
        String priority,
        boolean published,
        LocalDateTime publishedAt,
        LocalDateTime expiresAt
) {
}