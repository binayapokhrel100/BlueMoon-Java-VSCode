package edu.bluemoon.apartments.data;

public record CommunityNewsSummary(
        long newsRecords,
        long activeNews,
        long hiddenNews
) {
}