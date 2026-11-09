package edu.bluemoon.apartments.data;

public record ResidentAccount(
        long id,
        String firstName,
        String lastName,
        String email,
        String passwordHash,
        String phone,
        String role,
        boolean active,
        Long apartmentId
) {
    public String fullName() {
        return firstName + " " + lastName;
    }
}