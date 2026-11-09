package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record TenantArchiveActivity(
        long id,
        String residentName,
        String email,
        String reason,
        LocalDateTime archivedAt
) {
}