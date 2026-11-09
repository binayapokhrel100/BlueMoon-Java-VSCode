package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ApartmentTransferCandidate(
        long leaseId,
        long residentId,
        String residentName,
        String residentEmail,
        long currentApartmentId,
        String currentUnitNumber,
        LocalDate leaseStartDate,
        LocalDate leaseEndDate,
        BigDecimal monthlyRent,
        BigDecimal securityDeposit
) {}