package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LeaseRenewalOption {
    private final long leaseId;
    private final long residentId;
    private final String residentName;
    private final String residentEmail;
    private final String unitNumber;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final BigDecimal monthlyRent;
    private final BigDecimal securityDeposit;

    public LeaseRenewalOption(
            long leaseId,
            long residentId,
            String residentName,
            String residentEmail,
            String unitNumber,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal monthlyRent,
            BigDecimal securityDeposit
    ) {
        this.leaseId = leaseId;
        this.residentId = residentId;
        this.residentName = residentName;
        this.residentEmail = residentEmail;
        this.unitNumber = unitNumber;
        this.startDate = startDate;
        this.endDate = endDate;
        this.monthlyRent = monthlyRent;
        this.securityDeposit = securityDeposit;
    }

    public long getLeaseId() { return leaseId; }
    public long getResidentId() { return residentId; }
    public String getResidentName() { return residentName; }
    public String getResidentEmail() { return residentEmail; }
    public String getUnitNumber() { return unitNumber; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getMonthlyRent() { return monthlyRent; }
    public BigDecimal getSecurityDeposit() { return securityDeposit; }
}