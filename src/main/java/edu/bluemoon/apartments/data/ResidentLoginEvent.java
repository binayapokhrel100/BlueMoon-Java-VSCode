package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record ResidentLoginEvent(
        long id,
        String eventType,
        boolean success,
        String deviceName,
        String browserName,
        String locationLabel,
        LocalDateTime createdAt
) {
}