package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record AdminEmployeeRecord(
        long userId,
        String employeeId,
        String firstName,
        String lastName,
        String email,
        String assignedRole,
        boolean active,
        LocalDateTime createdAt
) {
    public String fullName() {
        return firstName + " " + lastName;
    }
}