package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record AdminRoleHistoryRecord(
        long id,
        long administratorId,
        String administratorName,
        Long changedBy,
        String previousRole,
        String newRole,
        String action,
        String reason,
        LocalDateTime createdAt
) {
}