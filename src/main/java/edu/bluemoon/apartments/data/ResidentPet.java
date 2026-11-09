package edu.bluemoon.apartments.data;

import java.math.BigDecimal;

public record ResidentPet(
        long id,
        long residentId,
        String petName,
        String animalType,
        String breed,
        BigDecimal weightLbs,
        String approvalStatus
) {}