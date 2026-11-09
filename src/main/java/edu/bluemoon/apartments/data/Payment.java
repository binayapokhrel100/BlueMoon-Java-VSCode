package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Payment {
    private final long id;
    private final BigDecimal amount;
    private final BigDecimal processingFee;
    private final LocalDate paymentMonth;
    private final String paymentMethod;
    private final String status;
    private final String confirmationNumber;
    private final LocalDateTime paidAt;

    /**
     * Compatibility constructor for code that does not provide a processing fee.
     */
    public Payment(
            long id,
            BigDecimal amount,
            LocalDate paymentMonth,
            String paymentMethod,
            String status,
            String confirmationNumber,
            LocalDateTime paidAt) {
        this(
                id,
                amount,
                BigDecimal.ZERO,
                paymentMonth,
                paymentMethod,
                status,
                confirmationNumber,
                paidAt);
    }

    public Payment(
            long id,
            BigDecimal amount,
            BigDecimal processingFee,
            LocalDate paymentMonth,
            String paymentMethod,
            String status,
            String confirmationNumber,
            LocalDateTime paidAt) {
        this.id = id;
        this.amount = amount;
        this.processingFee = processingFee == null
                ? BigDecimal.ZERO
                : processingFee;
        this.paymentMonth = paymentMonth;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.confirmationNumber = confirmationNumber;
        this.paidAt = paidAt;
    }

    public long getId() {
        return id;
    }

    /**
     * Amount applied to the bill, excluding the processing fee.
     */
    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getProcessingFee() {
        return processingFee;
    }

    /**
     * Payment amount plus the processing fee.
     */
    public BigDecimal getTotalAmount() {
        return amount.add(processingFee);
    }

    public LocalDate getPaymentMonth() {
        return paymentMonth;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getStatus() {
        return status;
    }

    public String getConfirmationNumber() {
        return confirmationNumber;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}