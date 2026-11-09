package edu.bluemoon.apartments.data;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class LeaseRenewalHistoryEntry {
    private final String residentName;
    private final String unitNumber;
    private final LocalDate previousEndDate;
    private final LocalDate newEndDate;
    private final String renewalNotes;
    private final LocalDateTime createdAt;

    public LeaseRenewalHistoryEntry(
            String residentName,
            String unitNumber,
            LocalDate previousEndDate,
            LocalDate newEndDate,
            String renewalNotes,
            LocalDateTime createdAt
    ) {
        this.residentName = residentName;
        this.unitNumber = unitNumber;
        this.previousEndDate = previousEndDate;
        this.newEndDate = newEndDate;
        this.renewalNotes = renewalNotes;
        this.createdAt = createdAt;
    }

    public String getResidentName() { return residentName; }
    public String getUnitNumber() { return unitNumber; }
    public LocalDate getPreviousEndDate() { return previousEndDate; }
    public LocalDate getNewEndDate() { return newEndDate; }
    public String getRenewalNotes() { return renewalNotes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}