package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record MaintenanceManagementRequest(
        long id,
        String requestNumber,
        String residentName,
        String unitNumber,
        String category,
        String locationDetail,
        String description,
        String urgency,
        String status,
        String technicianName,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        LocalDateTime createdAt
) {
}