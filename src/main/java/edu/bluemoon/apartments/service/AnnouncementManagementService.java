package edu.bluemoon.apartments.service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import edu.bluemoon.apartments.data.AnnouncementManagementDao;
import edu.bluemoon.apartments.data.AnnouncementRecord;
import edu.bluemoon.apartments.data.AnnouncementSummary;
import edu.bluemoon.apartments.web.AnnouncementForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnouncementManagementService {
    private static final Set<String> ALLOWED_PRIORITIES = Set.of(
            "Normal",
            "Important",
            "Urgent"
    );

    private final AnnouncementManagementDao announcementManagementDao;
    private final ResidentNotificationService notificationService;

    public AnnouncementManagementService(
            AnnouncementManagementDao announcementManagementDao,
            ResidentNotificationService notificationService) {
        this.announcementManagementDao = announcementManagementDao;
        this.notificationService = notificationService;
    }

    public AnnouncementSummary summary() {
        return announcementManagementDao.getSummary();
    }

    public List<AnnouncementRecord> recentAnnouncements(
            String search,
            String visibility) {
        String searchText = search == null
                ? ""
                : search.trim().toLowerCase(Locale.ROOT);
        String selectedVisibility = visibility == null
                ? "all"
                : visibility.trim();

        return announcementManagementDao.findRecentAnnouncements().stream()
                .filter(announcement -> matchesSearch(announcement, searchText))
                .filter(announcement -> matchesVisibility(
                        announcement,
                        selectedVisibility))
                .toList();
    }

    public AnnouncementRecord findAnnouncement(long id) {
        return announcementManagementDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "The announcement could not be found."));
    }

    @Transactional
    public void saveAnnouncement(AnnouncementForm form) {
        String title = cleanRequired(
                form.getTitle(),
                "Enter an announcement title.");
        String message = cleanRequired(
                form.getMessage(),
                "Enter an announcement message.");
        String category = cleanRequired(
                form.getCategory(),
                "Choose or enter a category.");
        String priority = cleanRequired(
                form.getPriority(),
                "Choose a priority.");

        if (title.length() > 255) {
            throw new IllegalArgumentException(
                    "The title must be 255 characters or fewer.");
        }

        if (category.length() > 100) {
            throw new IllegalArgumentException(
                    "The category must be 100 characters or fewer.");
        }

        if (!ALLOWED_PRIORITIES.contains(priority)) {
            throw new IllegalArgumentException(
                    "Choose Normal, Important, or Urgent priority.");
        }

        LocalDate expirationDate = form.getExpirationDate();
        LocalDate todayUtc = LocalDate.now(ZoneOffset.UTC);

        if (form.isPublished()
                && expirationDate != null
                && expirationDate.isBefore(todayUtc)) {
            throw new IllegalArgumentException(
                    "A published announcement must have an expiration date today or later.");
        }

        if (form.getId() == null) {
            announcementManagementDao.create(
                    title,
                    message,
                    category,
                    priority,
                    form.isPublished(),
                    expirationDate);

            if (form.isPublished()) {
                notificationService.announcementPublished(title, message);
            }

            return;
        }

        AnnouncementRecord existing = announcementManagementDao.findById(form.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "The announcement could not be found."));

        int updatedRows = announcementManagementDao.update(
                form.getId(),
                title,
                message,
                category,
                priority,
                form.isPublished(),
                expirationDate);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The announcement could not be saved.");
        }

        if (form.isPublished() && !existing.published()) {
            notificationService.announcementPublished(title, message);
        }
    }

    private boolean matchesSearch(
            AnnouncementRecord announcement,
            String query) {
        if (query.isBlank()) {
            return true;
        }

        return contains(announcement.title(), query)
                || contains(announcement.category(), query)
                || contains(announcement.message(), query);
    }

    private boolean matchesVisibility(
            AnnouncementRecord announcement,
            String visibility) {
        if (visibility.isBlank() || "all".equalsIgnoreCase(visibility)) {
            return true;
        }

        if ("published".equalsIgnoreCase(visibility)) {
            return announcement.published();
        }

        if ("drafts".equalsIgnoreCase(visibility)) {
            return !announcement.published();
        }

        return true;
    }

    private boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private String cleanRequired(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(errorMessage);
        }

        return value.trim();
    }
}