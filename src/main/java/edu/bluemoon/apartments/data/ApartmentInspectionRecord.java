package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record ApartmentInspectionRecord(
        long id,
        long apartmentId,
        String unitNumber,
        Long residentId,
        String residentName,
        Long leaseId,
        String triggerType,
        String status,
        String inspectionNotes,
        String resolutionNotes,
        LocalDateTime createdAt,
        LocalDateTime inspectedAt,
        LocalDateTime approvedAt
) {}