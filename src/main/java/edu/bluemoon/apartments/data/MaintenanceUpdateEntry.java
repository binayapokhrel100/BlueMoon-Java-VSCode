package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record MaintenanceUpdateEntry(
        String status,
        String message,
        LocalDateTime createdAt
) {
}