package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Lease {
    private final long id;
    private final long residentId;
    private final long apartmentId;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final BigDecimal monthlyRent;
    private final BigDecimal securityDeposit;
    private final String status;

    public Lease(
            long id,
            long residentId,
            long apartmentId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal monthlyRent,
            BigDecimal securityDeposit,
            String status
    ) {
        this.id = id;
        this.residentId = residentId;
        this.apartmentId = apartmentId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.monthlyRent = monthlyRent;
        this.securityDeposit = securityDeposit;
        this.status = status;
    }

    public long getId() {
        return id;
    }

    public long getResidentId() {
        return residentId;
    }

    public long getApartmentId() {
        return apartmentId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getMonthlyRent() {
        return monthlyRent;
    }

    public BigDecimal getSecurityDeposit() {
        return securityDeposit;
    }

    public String getStatus() {
        return status;
    }
}