package edu.bluemoon.apartments.data;

import java.math.BigDecimal;

public record PetBillingSummary(
        long approvedPetCount,
        long petsApprovedThisMonth,
        BigDecimal petDeposit,
        BigDecimal monthlyPetRent) {
}