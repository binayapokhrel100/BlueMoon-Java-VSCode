package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DepositSettlementRecord(
        long id,
        long leaseId,
        String residentName,
        String residentEmail,
        String unitNumber,
        LocalDate leaseStartDate,
        LocalDate leaseEndDate,
        BigDecimal depositAmount,
        BigDecimal deductionsAmount,
        BigDecimal refundAmount,
        BigDecimal amountDue,
        String deductionNotes,
        String status,
        LocalDateTime createdAt,
        LocalDateTime approvedAt,
        String refundReference,
        LocalDateTime refundRecordedAt
) {
}