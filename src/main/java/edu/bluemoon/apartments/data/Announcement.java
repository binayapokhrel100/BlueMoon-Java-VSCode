package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public class Announcement {
    private final long id;
    private final String title;
    private final String message;
    private final String category;
    private final String priority;
    private final LocalDateTime publishedAt;

    public Announcement(
            long id,
            String title,
            String message,
            String category,
            String priority,
            LocalDateTime publishedAt
    ) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.category = category;
        this.priority = priority;
        this.publishedAt = publishedAt;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getCategory() {
        return category;
    }

    public String getPriority() {
        return priority;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }
}