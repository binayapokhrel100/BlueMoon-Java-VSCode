package edu.bluemoon.apartments.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import edu.bluemoon.apartments.data.AdminMaintenanceDao;
import edu.bluemoon.apartments.data.AdminMaintenanceRequest;
import edu.bluemoon.apartments.data.AdminResident;
import edu.bluemoon.apartments.data.AdminResidentDao;
import edu.bluemoon.apartments.data.Apartment;
import edu.bluemoon.apartments.data.ApartmentDao;
import edu.bluemoon.apartments.data.ApartmentInspectionDao;
import edu.bluemoon.apartments.data.ApartmentInspectionRecord;
import edu.bluemoon.apartments.data.ApartmentTransferCandidate;
import edu.bluemoon.apartments.data.ApartmentTransferDao;
import edu.bluemoon.apartments.data.ApartmentTransferHistoryEntry;
import edu.bluemoon.apartments.data.DepositSettlementDao;
import edu.bluemoon.apartments.data.DepositSettlementRecord;
import edu.bluemoon.apartments.data.EligibleDepositSettlement;
import edu.bluemoon.apartments.data.Lease;
import edu.bluemoon.apartments.data.LeaseDao;
import edu.bluemoon.apartments.data.LeaseMoveOutDao;
import edu.bluemoon.apartments.data.LeaseMoveOutRecord;
import edu.bluemoon.apartments.data.LeaseRenewalHistoryEntry;
import edu.bluemoon.apartments.data.LeaseRenewalOption;
import edu.bluemoon.apartments.data.ResidentEditRecord;
import edu.bluemoon.apartments.data.ResidentPetDao;
import edu.bluemoon.apartments.data.ResidentProfileDao;
import edu.bluemoon.apartments.web.ResidentEditForm;
import edu.bluemoon.apartments.web.ResidentRegistrationForm;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
        private final AdminResidentDao adminResidentDao;
        private final AdminMaintenanceDao adminMaintenanceDao;
        private final LeaseMoveOutDao leaseMoveOutDao;
        private final ApartmentDao apartmentDao;
        private final ResidentAccessCodeService residentAccessCodeService;
        private final ApartmentTransferDao apartmentTransferDao;
        private final LeaseDao leaseDao;
        private final ResidentProfileDao residentProfileDao;
        private final DepositSettlementDao depositSettlementDao;
        private final ResidentPetDao residentPetDao;
        private final ApartmentInspectionDao apartmentInspectionDao;
        private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

        public AdminService(
                        AdminResidentDao adminResidentDao,
                        AdminMaintenanceDao adminMaintenanceDao,
                        ApartmentDao apartmentDao,
                        ApartmentTransferDao apartmentTransferDao,
                        LeaseDao leaseDao,
                        ResidentProfileDao residentProfileDao,
                        ResidentPetDao residentPetDao,
                        DepositSettlementDao depositSettlementDao,
                        LeaseMoveOutDao leaseMoveOutDao,
                        ApartmentInspectionDao apartmentInspectionDao,
                        ResidentAccessCodeService residentAccessCodeService) {
                this.adminResidentDao = adminResidentDao;
                this.adminMaintenanceDao = adminMaintenanceDao;
                this.apartmentDao = apartmentDao;
                this.apartmentTransferDao = apartmentTransferDao;
                this.leaseDao = leaseDao;
                this.residentProfileDao = residentProfileDao;
                this.residentAccessCodeService = residentAccessCodeService;
                this.residentPetDao = residentPetDao;
                this.depositSettlementDao = depositSettlementDao;
                this.leaseMoveOutDao = leaseMoveOutDao;
                this.apartmentInspectionDao = apartmentInspectionDao;
        }

        public ResidentEditRecord residentForEdit(long residentId) {
                return adminResidentDao.findResidentForEdit(residentId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "The resident could not be found."));
        }

        public List<ApartmentTransferHistoryEntry> apartmentTransferHistory() {
                return apartmentTransferDao.findTransferHistory();
        }

        public List<AdminResident> residents() {
                return adminResidentDao.findAllResidents();
        }

        public List<Apartment> apartments() {
                return apartmentDao.findAll();
        }

        public List<LeaseMoveOutRecord> activeLeasesForMoveOut() {
                return leaseMoveOutDao.findActiveLeases();
        }

        public List<AdminMaintenanceRequest> maintenanceRequests() {
                return adminMaintenanceDao.findAllRequests();
        }

        public boolean isApartmentClearedForOccupancy(long apartmentId) {
                return apartmentInspectionDao.isApartmentClearedForOccupancy(apartmentId);
        }

        public List<EligibleDepositSettlement> eligibleDepositSettlements() {
                return depositSettlementDao.findEligibleLeases();
        }

        public List<DepositSettlementRecord> depositSettlements() {
                return depositSettlementDao.findAllSettlements();
        }

        @Transactional
        public void createDepositSettlementDraft(long leaseId, long adminId) {
                int insertedRows = depositSettlementDao.createDraft(leaseId, adminId);

                if (insertedRows != 1) {
                        throw new IllegalStateException(
                                        "This lease is not eligible for settlement. It must be terminated, "
                                                        + "have an approved move-out inspection, and have no existing settlement.");
                }
        }

        @Transactional
        public void updateDepositSettlementDraft(
                        long settlementId,
                        BigDecimal deductionsAmount,
                        String deductionNotes) {
                if (deductionsAmount == null || deductionsAmount.signum() < 0) {
                        throw new IllegalArgumentException(
                                        "Enter a deduction amount of zero or greater.");
                }

                String cleanedNotes = deductionNotes == null ? "" : deductionNotes.trim();

                if (deductionsAmount.signum() > 0 && cleanedNotes.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Explain the deductions before saving the settlement.");
                }

                if (cleanedNotes.length() > 2000) {
                        throw new IllegalArgumentException(
                                        "Deduction notes must be 2,000 characters or fewer.");
                }

                int updatedRows = depositSettlementDao.updateDraft(
                                settlementId,
                                deductionsAmount,
                                cleanedNotes.isBlank() ? null : cleanedNotes);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "This settlement could not be updated. It may no longer be a draft.");
                }
        }

        @Transactional
        public void approveDepositSettlement(
                        long settlementId,
                        long adminId,
                        boolean confirmed) {
                if (!confirmed) {
                        throw new IllegalArgumentException(
                                        "Confirm that you reviewed and approve this settlement.");
                }

                int updatedRows = depositSettlementDao.approveDraft(settlementId, adminId);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "This settlement could not be approved. Check that it is still a draft.");
                }
        }

        @Transactional
        public void recordDepositRefund(
                        long settlementId,
                        String refundReference,
                        long adminId,
                        boolean confirmed) {
                if (!confirmed) {
                        throw new IllegalArgumentException(
                                        "Confirm that the refund was already paid outside Blue Moon Apartments.");
                }

                if (refundReference == null || refundReference.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the refund payment reference.");
                }

                String cleanedReference = refundReference.trim();

                if (cleanedReference.length() > 150) {
                        throw new IllegalArgumentException(
                                        "The refund reference must be 150 characters or fewer.");
                }

                int updatedRows = depositSettlementDao.recordRefund(
                                settlementId,
                                cleanedReference,
                                adminId);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "The refund could not be recorded. It must be an approved settlement "
                                                        + "with a refundable amount greater than zero.");
                }
        }

        @Transactional
        public void completeMoveOut(
                        long leaseId,
                        long adminId,
                        String reason,
                        boolean confirmed) {
                if (!confirmed) {
                        throw new IllegalArgumentException(
                                        "Confirm that the move-out is effective today.");
                }

                if (reason == null || reason.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter a reason for the lease termination.");
                }

                String cleanedReason = reason.trim();

                if (cleanedReason.length() > 2000) {
                        throw new IllegalArgumentException(
                                        "The reason must be 2,000 characters or fewer.");
                }

                LeaseMoveOutRecord lease = leaseMoveOutDao.findActiveLease(leaseId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "That resident does not have an active lease."));

                LocalDate moveOutDate = LocalDate.now();

                leaseMoveOutDao.recordMoveOut(
                                lease,
                                adminId,
                                cleanedReason,
                                moveOutDate);

                leaseDao.terminateActiveLease(leaseId);

                if (!leaseMoveOutDao.deactivateResident(lease.residentId())) {
                        throw new IllegalStateException(
                                        "The resident account could not be deactivated.");
                }

                apartmentDao.markAvailable(lease.apartmentId());

                apartmentInspectionDao.createPendingInspection(
                                lease.apartmentId(),
                                lease.residentId(),
                                leaseId,
                                "move_out",
                                adminId);
        }

        @Transactional
        public void updateResident(long residentId, ResidentEditForm form) {
                if (form == null) {
                        throw new IllegalArgumentException(
                                        "Resident information is required.");
                }

                ResidentEditRecord currentResident = adminResidentDao
                                .findResidentForEdit(residentId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "The resident could not be found."));

                if (form.getFirstName() == null || form.getFirstName().isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the resident's first name.");
                }

                if (form.getLastName() == null || form.getLastName().isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the resident's last name.");
                }

                if (form.getEmail() == null || form.getEmail().isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the resident's email address.");
                }

                if (form.getApartmentId() == null) {
                        throw new IllegalArgumentException(
                                        "Choose an apartment for the resident.");
                }

                String firstName = form.getFirstName().trim();
                String lastName = form.getLastName().trim();
                String email = form.getEmail().trim().toLowerCase(Locale.ROOT);

                long newApartmentId = form.getApartmentId();
                Long currentApartmentId = currentResident.apartmentId();

                boolean apartmentChanged = currentApartmentId == null
                                || currentApartmentId.longValue() != newApartmentId;

                if (apartmentChanged) {
                        Apartment newApartment = apartmentDao.findAll().stream()
                                        .filter(apartment -> apartment.id() == newApartmentId)
                                        .findFirst()
                                        .orElseThrow(() -> new IllegalArgumentException(
                                                        "The selected apartment could not be found."));

                        if (newApartment.occupied()) {
                                throw new IllegalStateException(
                                                "That apartment is already occupied. Choose an available apartment.");
                        }

                        if (!apartmentInspectionDao.isApartmentClearedForOccupancy(
                                        newApartmentId)) {
                                throw new IllegalStateException(
                                                "This apartment is unavailable until its move-out inspection is approved.");
                        }

                        LocalDate today = LocalDate.now();
                        LocalDate leaseStartDate = form.getLeaseStartDate();
                        LocalDate leaseEndDate = form.getLeaseEndDate();

                        if (leaseStartDate == null || leaseEndDate == null) {
                                throw new IllegalArgumentException(
                                                "Enter the start and end dates for the new lease.");
                        }

                        if (leaseStartDate.isAfter(today)) {
                                throw new IllegalArgumentException(
                                                "The new active lease cannot start in the future.");
                        }

                        if (!leaseEndDate.isAfter(today)) {
                                throw new IllegalArgumentException(
                                                "The new lease end date must be after today.");
                        }

                        BigDecimal securityDeposit = form.getSecurityDeposit() == null
                                        ? BigDecimal.ZERO
                                        : form.getSecurityDeposit();

                        if (securityDeposit.signum() < 0) {
                                throw new IllegalArgumentException(
                                                "The security deposit cannot be negative.");
                        }

                        Lease previousLease = currentApartmentId == null
                                        ? null
                                        : leaseDao.findActiveForResident(residentId).orElse(null);

                        apartmentDao.markOccupied(newApartmentId);

                        if (currentApartmentId != null) {
                                leaseDao.closeActiveForTransfer(residentId, today);
                        }

                        boolean residentUpdated = adminResidentDao.updateResidentDetails(
                                        residentId,
                                        firstName,
                                        lastName,
                                        email,
                                        form.getPhone(),
                                        form.isActive());

                        if (!residentUpdated) {
                                throw new IllegalStateException(
                                                "The resident details could not be updated.");
                        }

                        boolean apartmentAssignmentUpdated = adminResidentDao.updateResidentApartment(
                                        residentId,
                                        newApartmentId);

                        if (!apartmentAssignmentUpdated) {
                                throw new IllegalStateException(
                                                "The resident's apartment assignment could not be updated.");
                        }

                        if (currentApartmentId != null) {
                                apartmentDao.markAvailable(currentApartmentId);

                                apartmentInspectionDao.createPendingInspection(
                                                currentApartmentId,
                                                residentId,
                                                previousLease == null ? null : previousLease.getId(),
                                                "transfer",
                                                null);
                        }

                        leaseDao.createForResident(
                                        residentId,
                                        newApartmentId,
                                        leaseStartDate,
                                        leaseEndDate,
                                        securityDeposit);

                        return;
                }

                boolean residentUpdated = adminResidentDao.updateResidentDetails(
                                residentId,
                                firstName,
                                lastName,
                                email,
                                form.getPhone(),
                                form.isActive());

                if (!residentUpdated) {
                        throw new IllegalStateException(
                                        "The resident details could not be updated.");
                }
        }

        @Transactional
        public String addResident(ResidentRegistrationForm form, long adminId) {
                if (form == null) {
                        throw new IllegalArgumentException(
                                        "Resident information is required.");
                }

                if (form.getFirstName() == null || form.getFirstName().isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the resident's first name.");
                }

                if (form.getLastName() == null || form.getLastName().isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the resident's last name.");
                }

                if (form.getEmail() == null || form.getEmail().isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the resident's email address.");
                }

                if (form.getApartmentId() == null) {
                        throw new IllegalArgumentException(
                                        "Choose an apartment for the resident.");
                }

                LocalDate today = LocalDate.now();
                LocalDate leaseStartDate = form.getLeaseStartDate();
                LocalDate leaseEndDate = form.getLeaseEndDate();

                if (leaseStartDate == null || leaseEndDate == null) {
                        throw new IllegalArgumentException(
                                        "Enter both lease dates.");
                }

                if (leaseStartDate.isAfter(today)) {
                        throw new IllegalArgumentException(
                                        "An active lease cannot start in the future.");
                }

                if (!leaseEndDate.isAfter(leaseStartDate)) {
                        throw new IllegalArgumentException(
                                        "The lease end date must be after the start date.");
                }

                if (leaseEndDate.isBefore(today)) {
                        throw new IllegalArgumentException(
                                        "The lease end date cannot be in the past.");
                }

                BigDecimal securityDeposit = form.getSecurityDeposit() == null
                                ? BigDecimal.ZERO
                                : form.getSecurityDeposit();

                if (securityDeposit.signum() < 0) {
                        throw new IllegalArgumentException(
                                        "The security deposit cannot be negative.");
                }

                boolean hasPetName = form.getPetName() != null
                                && !form.getPetName().isBlank();
                boolean hasAnimalType = form.getAnimalType() != null
                                && !form.getAnimalType().isBlank();

                if (hasPetName != hasAnimalType) {
                        throw new IllegalArgumentException(
                                        "Enter both the pet name and animal type, or leave both blank.");
                }

                long apartmentId = form.getApartmentId();

                Apartment apartment = apartmentDao.findAll().stream()
                                .filter(item -> item.id() == apartmentId)
                                .findFirst()
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "The selected apartment could not be found."));

                if (apartment.occupied()) {
                        throw new IllegalStateException(
                                        "That apartment is already occupied. Choose an available apartment.");
                }

                if (!apartmentInspectionDao.isApartmentClearedForOccupancy(apartmentId)) {
                        throw new IllegalStateException(
                                        "This apartment is unavailable until its move-out inspection is approved.");
                }

                String normalizedEmail = form.getEmail().trim().toLowerCase(Locale.ROOT);
                String unusableRandomPassword = java.util.UUID.randomUUID().toString();
                String passwordHash = passwordEncoder.encode(unusableRandomPassword);

                long residentId = adminResidentDao.createResident(
                                form.getFirstName().trim(),
                                form.getLastName().trim(),
                                normalizedEmail,
                                passwordHash,
                                form.getPhone(),
                                apartmentId);

                apartmentDao.markOccupied(apartmentId);

                residentProfileDao.createForResident(
                                residentId,
                                form.getSecondaryEmail(),
                                form.getSecondaryPhone(),
                                form.getEmergencyContactName(),
                                form.getEmergencyContactPhone(),
                                form.getPreferredContactMethod());

                leaseDao.createForResident(
                                residentId,
                                apartmentId,
                                leaseStartDate,
                                leaseEndDate,
                                securityDeposit);

                if (hasPetName) {
                        residentPetDao.createForResident(
                                        residentId,
                                        form.getPetName().trim(),
                                        form.getAnimalType().trim(),
                                        form.getBreed(),
                                        form.getWeightLbs());
                }

                return residentAccessCodeService.issueActivationCode(residentId, adminId);
        }

        @Transactional
        public String issuePasswordResetCode(long residentId, long adminId) {
                return residentAccessCodeService.issuePasswordResetCode(
                                residentId,
                                adminId);
        }

        @Transactional
        public void renewLease(
                        long leaseId,
                        LocalDate newEndDate,
                        String renewalNotes,
                        Long adminId) {
                Lease lease = leaseDao.findActiveById(leaseId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "The active lease could not be found."));

                if (newEndDate == null || !newEndDate.isAfter(lease.getEndDate())) {
                        throw new IllegalArgumentException(
                                        "The new expiration date must be after the current expiration date.");
                }

                if (renewalNotes == null || renewalNotes.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter the renewal notes or agreement reference.");
                }

                String notes = renewalNotes.trim();

                if (notes.length() > 1000) {
                        throw new IllegalArgumentException(
                                        "Renewal notes must be 1,000 characters or fewer.");
                }

                int updatedRows = leaseDao.extendActiveLease(leaseId, newEndDate);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "The active lease could not be renewed.");
                }

                leaseDao.recordRenewalHistory(
                                lease.getId(),
                                lease.getResidentId(),
                                lease.getEndDate(),
                                newEndDate,
                                notes,
                                adminId);
        }

        public List<LeaseRenewalOption> activeLeasesForRenewal() {
                return leaseDao.findActiveLeasesForRenewal();
        }

        public List<LeaseRenewalHistoryEntry> leaseRenewalHistory() {
                return leaseDao.findRenewalHistory();
        }

        public List<ApartmentTransferCandidate> apartmentTransferCandidates() {
                return apartmentTransferDao.findTransferCandidates();
        }

        public List<ApartmentTransferHistoryEntry> apartmentTransferHistoryEntries() {
                return apartmentTransferDao.findTransferHistory();
        }

        @Transactional
        public void transferApartment(
                        long leaseId,
                        long destinationApartmentId,
                        long adminId,
                        String reason,
                        boolean confirmed) {
                if (!confirmed) {
                        throw new IllegalArgumentException(
                                        "Confirm that this transfer is authorized before submitting.");
                }

                if (reason == null || reason.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Enter a reason for the apartment transfer.");
                }

                String cleanedReason = reason.trim();

                if (cleanedReason.length() > 1000) {
                        throw new IllegalArgumentException(
                                        "The transfer reason must be 1,000 characters or fewer.");
                }

                ApartmentTransferCandidate resident = apartmentTransferDao
                                .findTransferCandidates()
                                .stream()
                                .filter(candidate -> candidate.leaseId() == leaseId)
                                .findFirst()
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "The resident's active lease could not be found."));

                Apartment destination = apartmentDao.findAll().stream()
                                .filter(apartment -> apartment.id() == destinationApartmentId)
                                .findFirst()
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "The selected apartment could not be found."));

                if (destination.occupied()) {
                        throw new IllegalArgumentException(
                                        "Choose an apartment that is currently vacant.");
                }

                if (!apartmentInspectionDao.isApartmentClearedForOccupancy(
                                destinationApartmentId)) {
                        throw new IllegalStateException(
                                        "This apartment is unavailable until its move-out inspection is approved.");
                }

                if (destination.id() == resident.currentApartmentId()) {
                        throw new IllegalArgumentException(
                                        "Choose an apartment different from the resident's current apartment.");
                }

                LocalDate transferDate = LocalDate.now();

                if (!resident.leaseEndDate().isAfter(transferDate)) {
                        throw new IllegalArgumentException(
                                        "This lease has expired and cannot be transferred.");
                }

                apartmentTransferDao.markDestinationOccupied(destinationApartmentId);
                apartmentTransferDao.closeCurrentLease(leaseId, transferDate);

                long newLeaseId = apartmentTransferDao.createNewLease(
                                resident.residentId(),
                                destinationApartmentId,
                                transferDate,
                                resident.leaseEndDate(),
                                resident.monthlyRent(),
                                resident.securityDeposit());

                apartmentTransferDao.updateResidentApartment(
                                resident.residentId(),
                                destinationApartmentId);

                apartmentTransferDao.markPreviousApartmentAvailable(
                                resident.currentApartmentId());

                apartmentTransferDao.recordTransfer(
                                resident.residentId(),
                                resident.leaseId(),
                                newLeaseId,
                                resident.currentApartmentId(),
                                destinationApartmentId,
                                transferDate,
                                transferDate,
                                resident.leaseEndDate(),
                                resident.monthlyRent(),
                                resident.securityDeposit(),
                                cleanedReason,
                                adminId);

                apartmentInspectionDao.createPendingInspection(
                                resident.currentApartmentId(),
                                resident.residentId(),
                                resident.leaseId(),
                                "transfer",
                                adminId);
        }

        public List<ApartmentInspectionRecord> apartmentInspections() {
                return apartmentInspectionDao.findAllInspections();
        }

        @Transactional
        public void submitApartmentInspection(
                        long inspectionId,
                        String inspectionNotes,
                        long adminId) {
                String notes = requireInspectionText(
                                inspectionNotes,
                                "Enter the inspection findings.");

                int updatedRows = apartmentInspectionDao.recordInspection(
                                inspectionId,
                                notes,
                                adminId);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "This inspection could not be submitted. It may no longer be awaiting inspection.");
                }
        }

        @Transactional
        public void approveApartmentInspection(
                        long inspectionId,
                        String resolutionNotes,
                        long adminId) {
                String notes = requireInspectionText(
                                resolutionNotes,
                                "Enter the approval or resolution notes.");

                int updatedRows = apartmentInspectionDao.approveInspection(
                                inspectionId,
                                notes,
                                adminId);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "This inspection could not be approved. It may no longer be awaiting approval.");
                }
        }

        @Transactional
        public void resumeApartmentInspection(
                        long inspectionId,
                        String repairNotes) {
                String notes = requireInspectionText(
                                repairNotes,
                                "Enter notes describing the completed repairs.");

                int updatedRows = apartmentInspectionDao.resumeInspection(
                                inspectionId,
                                notes);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "This inspection could not be resumed. It may no longer be on hold.");
                }
        }

        @Transactional
        public void holdApartmentInspection(
                        long inspectionId,
                        String reason,
                        long adminId) {
                String notes = requireInspectionText(
                                reason,
                                "Enter a reason for placing this inspection on hold.");

                int updatedRows = apartmentInspectionDao.putInspectionOnHold(
                                inspectionId,
                                notes,
                                adminId);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "This inspection could not be placed on hold.");
                }
        }

        private String requireInspectionText(String value, String errorMessage) {
                if (value == null || value.isBlank()) {
                        throw new IllegalArgumentException(errorMessage);
                }

                String cleanedValue = value.trim();

                if (cleanedValue.length() > 2000) {
                        throw new IllegalArgumentException(
                                        "Inspection notes must be 2,000 characters or fewer.");
                }

                return cleanedValue;
        }

        @Transactional
        public void createApartment(
                        String unitNumber,
                        Integer floor,
                        int bedrooms,
                        BigDecimal bathrooms,
                        Integer squareFeet,
                        BigDecimal monthlyRent,
                        boolean hasPatio,
                        String parkingType,
                        boolean petsAllowed,
                        BigDecimal petDeposit,
                        BigDecimal monthlyPetRent) {

                String cleanedUnitNumber = required(
                                unitNumber,
                                "Enter an apartment unit number.");
                String cleanedParkingType = normalizeParkingType(parkingType);
                BigDecimal cleanedPetDeposit = zeroIfNull(petDeposit);
                BigDecimal cleanedMonthlyPetRent = zeroIfNull(monthlyPetRent);

                validateApartmentDetails(
                                cleanedUnitNumber,
                                floor,
                                bedrooms,
                                bathrooms,
                                squareFeet,
                                monthlyRent,
                                cleanedParkingType,
                                cleanedPetDeposit,
                                cleanedMonthlyPetRent);

                apartmentDao.create(
                                cleanedUnitNumber,
                                floor,
                                bedrooms,
                                bathrooms,
                                squareFeet,
                                monthlyRent,
                                hasPatio,
                                cleanedParkingType,
                                petsAllowed,
                                cleanedPetDeposit,
                                cleanedMonthlyPetRent);
        }

        @Transactional
        public void updateApartment(
                        long apartmentId,
                        String unitNumber,
                        Integer floor,
                        int bedrooms,
                        BigDecimal bathrooms,
                        Integer squareFeet,
                        BigDecimal monthlyRent,
                        boolean hasPatio,
                        String parkingType,
                        boolean petsAllowed,
                        BigDecimal petDeposit,
                        BigDecimal monthlyPetRent) {

                String cleanedUnitNumber = required(
                                unitNumber,
                                "Enter an apartment unit number.");
                String cleanedParkingType = normalizeParkingType(parkingType);
                BigDecimal cleanedPetDeposit = zeroIfNull(petDeposit);
                BigDecimal cleanedMonthlyPetRent = zeroIfNull(monthlyPetRent);

                validateApartmentDetails(
                                cleanedUnitNumber,
                                floor,
                                bedrooms,
                                bathrooms,
                                squareFeet,
                                monthlyRent,
                                cleanedParkingType,
                                cleanedPetDeposit,
                                cleanedMonthlyPetRent);

                int updatedRows = apartmentDao.update(
                                apartmentId,
                                cleanedUnitNumber,
                                floor,
                                bedrooms,
                                bathrooms,
                                squareFeet,
                                monthlyRent,
                                hasPatio,
                                cleanedParkingType,
                                petsAllowed,
                                cleanedPetDeposit,
                                cleanedMonthlyPetRent);

                if (updatedRows != 1) {
                        throw new IllegalStateException(
                                        "The apartment could not be updated.");
                }
        }

        private void validateApartmentDetails(
                        String unitNumber,
                        Integer floor,
                        int bedrooms,
                        BigDecimal bathrooms,
                        Integer squareFeet,
                        BigDecimal monthlyRent,
                        String parkingType,
                        BigDecimal petDeposit,
                        BigDecimal monthlyPetRent) {

                if (unitNumber.length() > 20) {
                        throw new IllegalArgumentException(
                                        "The unit number must be 20 characters or fewer.");
                }

                if (floor != null && floor < 0) {
                        throw new IllegalArgumentException(
                                        "Floor must be zero or greater.");
                }

                if (bedrooms < 1) {
                        throw new IllegalArgumentException(
                                        "The apartment must have at least one bedroom.");
                }

                if (bathrooms == null || bathrooms.signum() <= 0) {
                        throw new IllegalArgumentException(
                                        "Enter a bathroom count greater than zero.");
                }

                if (squareFeet != null && squareFeet <= 0) {
                        throw new IllegalArgumentException(
                                        "Square footage must be greater than zero.");
                }

                if (monthlyRent == null || monthlyRent.signum() <= 0) {
                        throw new IllegalArgumentException(
                                        "Enter a monthly rent greater than zero.");
                }

                if (!("Covered Garage".equals(parkingType)
                                || "Open Parking".equals(parkingType)
                                || "None".equals(parkingType))) {
                        throw new IllegalArgumentException(
                                        "Choose Covered Garage, Open Parking, or None for parking.");
                }

                if (petDeposit.signum() < 0) {
                        throw new IllegalArgumentException(
                                        "Pet deposit cannot be negative.");
                }

                if (monthlyPetRent.signum() < 0) {
                        throw new IllegalArgumentException(
                                        "Monthly pet rent cannot be negative.");
                }
        }

        private String normalizeParkingType(String parkingType) {
                if (parkingType == null || parkingType.isBlank()) {
                        return "None";
                }

                String value = parkingType.trim();

                if (value.equalsIgnoreCase("Covered Garage")) {
                        return "Covered Garage";
                }

                if (value.equalsIgnoreCase("Open Parking")) {
                        return "Open Parking";
                }

                if (value.equalsIgnoreCase("None")) {
                        return "None";
                }

                throw new IllegalArgumentException(
                                "Choose Covered Garage, Open Parking, or None for parking.");
        }

        private BigDecimal zeroIfNull(BigDecimal value) {
                return value == null ? BigDecimal.ZERO : value;
        }

        private String required(String value, String errorMessage) {
                if (value == null || value.isBlank()) {
                        throw new IllegalArgumentException(errorMessage);
                }

                return value.trim();
        }
}