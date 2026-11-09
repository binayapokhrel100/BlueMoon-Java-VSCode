package edu.bluemoon.apartments.data;

public record ResidentProfile(
        long id,
        long userId,
        String secondaryEmail,
        String secondaryPhone,
        String emergencyContactName,
        String emergencyContactPhone,
        String preferredContactMethod
) {}