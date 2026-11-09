package edu.bluemoon.apartments.data;

import java.math.BigDecimal;

public record AdminPaymentSummary(
        long allPaymentRecords,
        long confirmedPayments,
        BigDecimal confirmedTotal,
        BigDecimal collectedThisMonth
) {
}