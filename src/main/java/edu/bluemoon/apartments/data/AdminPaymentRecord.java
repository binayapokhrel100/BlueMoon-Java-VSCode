package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminPaymentRecord(
        long paymentId,
        String residentName,
        String residentEmail,
        BigDecimal amount,
        LocalDate paymentMonth,
        String paymentMethod,
        String status,
        String confirmationNumber,
        LocalDateTime paidAt
) {
}