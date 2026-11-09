package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public class MaintenanceRequest {
    private final long id;
    private final String requestNumber;
    private final long residentId;
    private final long apartmentId;
    private final String category;
    private final String locationDetail;
    private final String description;
    private final String urgency;
    private final String status;
    private final String technicianName;
    private final LocalDateTime scheduledStart;
    private final LocalDateTime scheduledEnd;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public MaintenanceRequest(
            long id,
            String requestNumber,
            long residentId,
            long apartmentId,
            String category,
            String locationDetail,
            String description,
            String urgency,
            String status,
            String technicianName,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.requestNumber = requestNumber;
        this.residentId = residentId;
        this.apartmentId = apartmentId;
        this.category = category;
        this.locationDetail = locationDetail;
        this.description = description;
        this.urgency = urgency;
        this.status = status;
        this.technicianName = technicianName;
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public String getRequestNumber() {
        return requestNumber;
    }

    public long getResidentId() {
        return residentId;
    }

    public long getApartmentId() {
        return apartmentId;
    }

    public String getCategory() {
        return category;
    }

    public String getLocationDetail() {
        return locationDetail;
    }

    public String getDescription() {
        return description;
    }

    public String getUrgency() {
        return urgency;
    }

    public String getStatus() {
        return status;
    }

    public String getTechnicianName() {
        return technicianName;
    }

    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    public LocalDateTime getScheduledEnd() {
        return scheduledEnd;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}