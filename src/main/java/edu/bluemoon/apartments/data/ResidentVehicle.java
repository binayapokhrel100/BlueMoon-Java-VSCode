package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public class ResidentVehicle {
    private final long id;
    private final Integer vehicleYear;
    private final String make;
    private final String model;
    private final String color;
    private final String licensePlate;
    private final String licenseState;
    private final String parkingSpaceNumber;
    private final LocalDateTime createdAt;

    public ResidentVehicle(
            long id,
            Integer vehicleYear,
            String make,
            String model,
            String color,
            String licensePlate,
            String licenseState,
            String parkingSpaceNumber,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.vehicleYear = vehicleYear;
        this.make = make;
        this.model = model;
        this.color = color;
        this.licensePlate = licensePlate;
        this.licenseState = licenseState;
        this.parkingSpaceNumber = parkingSpaceNumber;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public Integer getVehicleYear() {
        return vehicleYear;
    }

    public String getMake() {
        return make;
    }

    public String getModel() {
        return model;
    }

    public String getColor() {
        return color;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public String getLicenseState() {
        return licenseState;
    }

    public String getParkingSpaceNumber() {
        return parkingSpaceNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}