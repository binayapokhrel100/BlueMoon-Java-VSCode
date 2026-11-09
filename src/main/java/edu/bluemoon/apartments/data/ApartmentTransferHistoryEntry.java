package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ApartmentTransferHistoryEntry(
        String residentName,
        String previousUnitNumber,
        String newUnitNumber,
        LocalDate transferDate,
        LocalDate leaseEndDate,
        BigDecimal monthlyRent,
        String reason,
        LocalDateTime createdAt
) {}