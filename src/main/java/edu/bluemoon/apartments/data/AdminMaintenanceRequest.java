package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public class AdminMaintenanceRequest {
    private final String requestNumber;
    private final String residentName;
    private final String residentEmail;
    private final String unitNumber;
    private final String category;
    private final String locationDetail;
    private final String description;
    private final String urgency;
    private final String status;
    private final LocalDateTime createdAt;

    public AdminMaintenanceRequest(
            String requestNumber,
            String residentName,
            String residentEmail,
            String unitNumber,
            String category,
            String locationDetail,
            String description,
            String urgency,
            String status,
            LocalDateTime createdAt
    ) {
        this.requestNumber = requestNumber;
        this.residentName = residentName;
        this.residentEmail = residentEmail;
        this.unitNumber = unitNumber;
        this.category = category;
        this.locationDetail = locationDetail;
        this.description = description;
        this.urgency = urgency;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getRequestNumber() {
        return requestNumber;
    }

    public String getResidentName() {
        return residentName;
    }

    public String getResidentEmail() {
        return residentEmail;
    }

    public String getUnitNumber() {
        return unitNumber;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}