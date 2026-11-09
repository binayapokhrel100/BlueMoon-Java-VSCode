package edu.bluemoon.apartments.data;

public record TenantArchiveCandidate(
        long residentId,
        String firstName,
        String lastName,
        String email,
        Long apartmentId,
        String unitNumber
) {
    public String residentName() {
        return firstName + " " + lastName;
    }
}