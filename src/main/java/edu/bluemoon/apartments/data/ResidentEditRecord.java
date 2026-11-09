package edu.bluemoon.apartments.data;

public record ResidentEditRecord(
        long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        Long apartmentId,
        String unitNumber,
        boolean active
) {
}