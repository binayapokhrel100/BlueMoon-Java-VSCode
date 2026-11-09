package edu.bluemoon.apartments.service;

import java.util.List;

import edu.bluemoon.apartments.data.ApartmentDao;
import edu.bluemoon.apartments.data.TenantArchiveActivity;
import edu.bluemoon.apartments.data.TenantArchiveCandidate;
import edu.bluemoon.apartments.data.TenantArchiveDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantArchiveService {
    private final TenantArchiveDao tenantArchiveDao;
    private final ApartmentDao apartmentDao;

    public TenantArchiveService(
            TenantArchiveDao tenantArchiveDao,
            ApartmentDao apartmentDao) {
        this.tenantArchiveDao = tenantArchiveDao;
        this.apartmentDao = apartmentDao;
    }

    public List<TenantArchiveCandidate> eligibleResidents() {
        return tenantArchiveDao.findEligibleResidents();
    }

    public List<TenantArchiveActivity> recentArchives() {
        return tenantArchiveDao.findRecentArchives();
    }

    @Transactional
    public void archiveResident(
            long residentId,
            long adminId,
            String reason,
            boolean confirmed) {
        if (!confirmed) {
            throw new IllegalArgumentException(
                    "Confirm that you want to archive this resident.");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Enter a reason for archiving this resident.");
        }

        String cleanedReason = reason.trim();

        if (cleanedReason.length() > 2000) {
            throw new IllegalArgumentException(
                    "The archive reason must be 2,000 characters or fewer.");
        }

        TenantArchiveCandidate resident = tenantArchiveDao.findEligibleResident(residentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "This resident is not eligible for archiving. "
                                + "Residents with active leases must complete move-out first."));

        tenantArchiveDao.recordArchive(
                resident,
                adminId,
                cleanedReason);

        if (resident.apartmentId() != null) {
            apartmentDao.releaseForArchivedResident(resident.apartmentId());
        }

        if (!tenantArchiveDao.deactivateAndUnassignResident(residentId)) {
            throw new IllegalStateException(
                    "The resident account could not be archived.");
        }
    }
}