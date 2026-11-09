package edu.bluemoon.apartments.data;

public record ApartmentSummary(
        int total,
        int occupied,
        int available
) {}