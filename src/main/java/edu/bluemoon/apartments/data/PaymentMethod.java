package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record PaymentMethod(
        long id,
        String methodType,
        String cardBrand,
        String lastFour,
        Integer expiryMonth,
        Integer expiryYear,
        boolean defaultMethod,
        LocalDateTime createdAt) {

    /*
     * Keeps older code that creates a PaymentMethod working.
     * Those methods are treated as credit cards.
     */
    public PaymentMethod(
            long id,
            String cardBrand,
            String lastFour,
            int expiryMonth,
            int expiryYear,
            boolean defaultMethod,
            LocalDateTime createdAt) {
        this(
                id,
                "credit_card",
                cardBrand,
                lastFour,
                expiryMonth,
                expiryYear,
                defaultMethod,
                createdAt);
    }
}