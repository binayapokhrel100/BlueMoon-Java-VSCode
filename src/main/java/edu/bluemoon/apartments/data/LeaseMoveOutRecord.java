package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LeaseMoveOutRecord(
        long leaseId,
        long residentId,
        long apartmentId,
        String firstName,
        String lastName,
        String email,
        String unitNumber,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal monthlyRent,
        BigDecimal securityDeposit
) {
    public String residentName() {
        return firstName + " " + lastName;
    }
}