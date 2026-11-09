package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record TenantHistoryResident(
        long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String unitNumber,
        boolean active,
        LocalDateTime createdAt
) {
    public String fullName() {
        return firstName + " " + lastName;
    }
}