package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record AdminSecurityEventRecord(
        long id,
        String eventSource,
        String eventType,
        String outcome,
        String accountEmail,
        Long administratorId,
        Long actorId,
        String ipAddress,
        String details,
        LocalDateTime createdAt
) {
}