package edu.bluemoon.apartments.data;

public record AnnouncementSummary(
        long allAnnouncements,
        long publishedNow,
        long drafts
) {
}