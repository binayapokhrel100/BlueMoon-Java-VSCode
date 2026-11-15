package edu.bluemoon.apartments.data;

import java.math.BigDecimal;

public record AdminPetApplication(
        long id,
        long residentId,
        String residentName,
        String residentEmail,
        String unitNumber,
        String petName,
        String animalType,
        String breed,
        BigDecimal weightLbs,
        String approvalStatus,
        boolean petsAllowed,
        BigDecimal petDeposit,
        BigDecimal monthlyPetRent) {
}