package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TenantHistoryEvent(
        LocalDateTime eventAt,
        String category,
        String eventName,
        String details,
        BigDecimal amount
) {
}