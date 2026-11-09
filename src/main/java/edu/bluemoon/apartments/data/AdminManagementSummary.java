package edu.bluemoon.apartments.data;

public record AdminManagementSummary(
        long administratorAccounts,
        long activeAdministrators,
        long assignedRoles
) {
}