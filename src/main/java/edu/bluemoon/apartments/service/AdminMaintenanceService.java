package edu.bluemoon.apartments.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import edu.bluemoon.apartments.data.MaintenanceManagementDao;
import edu.bluemoon.apartments.data.MaintenanceManagementRequest;
import edu.bluemoon.apartments.data.MaintenanceSummary;
import edu.bluemoon.apartments.data.MaintenanceUpdateEntry;
import edu.bluemoon.apartments.web.MaintenanceUpdateForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminMaintenanceService {
    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "Submitted",
            "Scheduled",
            "In Progress",
            "Completed",
            "Cancelled"
    );

    private final MaintenanceManagementDao maintenanceManagementDao;
    private final ResidentNotificationService notificationService;

    public AdminMaintenanceService(
            MaintenanceManagementDao maintenanceManagementDao,
            ResidentNotificationService notificationService) {
        this.maintenanceManagementDao = maintenanceManagementDao;
        this.notificationService = notificationService;
    }

    public MaintenanceSummary summary() {
        return maintenanceManagementDao.getSummary();
    }

    public List<MaintenanceManagementRequest> recentRequests(
            String search,
            String status,
            String urgency) {
        String searchText = search == null
                ? ""
                : search.trim().toLowerCase(Locale.ROOT);

        String selectedStatus = status == null ? "all" : status.trim();
        String selectedUrgency = urgency == null ? "all" : urgency.trim();

        return maintenanceManagementDao.findRecentRequests().stream()
                .filter(request -> matchesSearch(request, searchText))
                .filter(request -> matchesValue(request.status(), selectedStatus))
                .filter(request -> matchesValue(request.urgency(), selectedUrgency))
                .toList();
    }

    public MaintenanceManagementRequest findRecentRequest(long requestId) {
        return maintenanceManagementDao.findRecentRequests().stream()
                .filter(request -> request.id() == requestId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "The maintenance request could not be found."));
    }

    public List<MaintenanceUpdateEntry> requestHistory(long requestId) {
        if (!maintenanceManagementDao.requestExists(requestId)) {
            throw new IllegalArgumentException(
                    "The maintenance request could not be found.");
        }

        return maintenanceManagementDao.findUpdatesForRequest(requestId);
    }

    @Transactional
    public void updateRequest(MaintenanceUpdateForm form) {
        if (form.getRequestId() == null) {
            throw new IllegalArgumentException("Choose a maintenance request.");
        }

        if (form.getStatus() == null
                || !ALLOWED_STATUSES.contains(form.getStatus())) {
            throw new IllegalArgumentException(
                    "Choose a valid maintenance request status.");
        }

        if (form.getMessage() == null || form.getMessage().isBlank()) {
            throw new IllegalArgumentException(
                    "Enter a note describing this maintenance update.");
        }

        if (form.getMessage().trim().length() > 2000) {
            throw new IllegalArgumentException(
                    "The update note must be 2,000 characters or fewer.");
        }

        if (!maintenanceManagementDao.requestExists(form.getRequestId())) {
            throw new IllegalArgumentException(
                    "The maintenance request could not be found.");
        }

        LocalDateTime scheduledStart = null;
        LocalDateTime scheduledEnd = null;

        if ("Scheduled".equals(form.getStatus())) {
            if (form.getAppointmentDate() == null
                    || form.getStartTime() == null
                    || form.getEndTime() == null) {
                throw new IllegalArgumentException(
                        "Enter the appointment date, start time, and end time.");
            }

            if (!form.getEndTime().isAfter(form.getStartTime())) {
                throw new IllegalArgumentException(
                        "The appointment end time must be after the start time.");
            }

            scheduledStart = LocalDateTime.of(
                    form.getAppointmentDate(),
                    form.getStartTime());

            scheduledEnd = LocalDateTime.of(
                    form.getAppointmentDate(),
                    form.getEndTime());
        }

        int updatedRows = maintenanceManagementDao.updateRequest(
                form.getRequestId(),
                form.getStatus(),
                form.getTechnicianName(),
                scheduledStart,
                scheduledEnd);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The maintenance request could not be updated.");
        }

        String updateNote = form.getMessage().trim();

        maintenanceManagementDao.addUpdateHistory(
                form.getRequestId(),
                form.getStatus(),
                updateNote);

        notificationService.maintenanceUpdated(
                form.getRequestId(),
                form.getStatus(),
                updateNote);
    }

    private boolean matchesSearch(
            MaintenanceManagementRequest request,
            String query) {
        if (query.isBlank()) {
            return true;
        }

        return contains(request.requestNumber(), query)
                || contains(request.residentName(), query)
                || contains(request.unitNumber(), query)
                || contains(request.category(), query);
    }

    private boolean matchesValue(String actual, String selected) {
        return selected.isBlank()
                || "all".equalsIgnoreCase(selected)
                || (actual != null && actual.equalsIgnoreCase(selected));
    }

    private boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query);
    }
}