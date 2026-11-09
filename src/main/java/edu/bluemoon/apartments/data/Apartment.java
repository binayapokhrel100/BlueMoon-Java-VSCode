package edu.bluemoon.apartments.data;

import java.math.BigDecimal;

public record Apartment(
        long id,
        String unitNumber,
        Integer floor,
        int bedrooms,
        BigDecimal bathrooms,
        Integer squareFeet,
        BigDecimal monthlyRent,
        boolean occupied,
        boolean hasPatio,
        String parkingType,
        boolean petsAllowed,
        BigDecimal petDeposit,
        BigDecimal monthlyPetRent
) {}