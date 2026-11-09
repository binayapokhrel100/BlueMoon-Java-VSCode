package edu.bluemoon.apartments.data;

public record MaintenanceSummary(
        long allRequests,
        long openRequests,
        long completedRequests
) {
}