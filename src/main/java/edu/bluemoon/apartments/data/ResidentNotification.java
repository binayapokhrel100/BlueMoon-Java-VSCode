package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record ResidentNotification(
        long id,
        String title,
        String message,
        String notificationType,
        boolean read,
        boolean alert,
        LocalDateTime createdAt
) {
}