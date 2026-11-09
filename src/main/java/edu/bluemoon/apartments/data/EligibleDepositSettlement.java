package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record EligibleDepositSettlement(
        long leaseId,
        long residentId,
        String residentName,
        String residentEmail,
        long apartmentId,
        String unitNumber,
        LocalDate leaseStartDate,
        LocalDate leaseEndDate,
        BigDecimal securityDeposit,
        LocalDateTime inspectionApprovedAt
) {
}