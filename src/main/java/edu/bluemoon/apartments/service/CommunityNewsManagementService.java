package edu.bluemoon.apartments.service;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import edu.bluemoon.apartments.data.CommunityNewsImage;
import edu.bluemoon.apartments.data.CommunityNewsManagementDao;
import edu.bluemoon.apartments.data.CommunityNewsRecord;
import edu.bluemoon.apartments.data.CommunityNewsSummary;
import edu.bluemoon.apartments.web.CommunityNewsForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CommunityNewsManagementService {
    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;

    private final CommunityNewsManagementDao communityNewsManagementDao;
    private final ResidentNotificationService notificationService;

    public CommunityNewsManagementService(
            CommunityNewsManagementDao communityNewsManagementDao,
            ResidentNotificationService notificationService) {
        this.communityNewsManagementDao = communityNewsManagementDao;
        this.notificationService = notificationService;
    }

    public CommunityNewsSummary summary() {
        return communityNewsManagementDao.getSummary();
    }

    public List<CommunityNewsRecord> recentNews(
            String search,
            String visibility) {
        String searchText = search == null
                ? ""
                : search.trim().toLowerCase(Locale.ROOT);

        String selectedVisibility = visibility == null
                ? "all"
                : visibility.trim();

        return communityNewsManagementDao.findRecentNews().stream()
                .filter(news -> matchesSearch(news, searchText))
                .filter(news -> matchesVisibility(news, selectedVisibility))
                .toList();
    }

    public CommunityNewsRecord findNews(long newsId) {
        return communityNewsManagementDao.findById(newsId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "The community news item could not be found."));
    }

    public Optional<CommunityNewsImage> findImage(long newsId) {
        return communityNewsManagementDao.findImage(newsId);
    }

    @Transactional
    public void saveNews(CommunityNewsForm form) {
        String title = required(form.getTitle(), "Enter a headline.");
        String summary = required(form.getSummary(), "Enter a summary.");
        String category = required(form.getCategory(), "Enter a category.");
        String sourceName = optional(form.getSourceName());
        String sourceUrl = optional(form.getSourceUrl());

        if (title.length() > 255) {
            throw new IllegalArgumentException(
                    "The headline must be 255 characters or fewer.");
        }

        if (summary.length() > 10000) {
            throw new IllegalArgumentException(
                    "The summary must be 10,000 characters or fewer.");
        }

        if (category.length() > 100) {
            throw new IllegalArgumentException(
                    "The category must be 100 characters or fewer.");
        }

        if (sourceName != null && sourceName.length() > 150) {
            throw new IllegalArgumentException(
                    "The source name must be 150 characters or fewer.");
        }

        if (sourceUrl != null) {
            if (sourceUrl.length() > 1000) {
                throw new IllegalArgumentException(
                        "The source URL must be 1,000 characters or fewer.");
            }

            validateSourceUrl(sourceUrl);
        }

        MultipartFile imageFile = form.getImageFile();
        boolean replaceImage = false;
        byte[] imageData = null;
        String imageContentType = null;

        if (imageFile != null && !imageFile.isEmpty()) {
            replaceImage = true;
            validateImage(imageFile);

            try {
                imageData = imageFile.getBytes();
                imageContentType =
                        normalizedImageContentType(imageFile.getContentType());
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "The uploaded image could not be read.",
                        exception);
            }
        }

        if (form.getId() == null) {
            communityNewsManagementDao.create(
                    title,
                    summary,
                    category,
                    sourceName,
                    sourceUrl,
                    form.isActive(),
                    imageData,
                    imageContentType);

            if (form.isActive()) {
                notificationService.communityNewsPublished(title, summary);
            }

            return;
        }

        CommunityNewsRecord existing =
                communityNewsManagementDao.findById(form.getId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "The community news item could not be found."));

        int updatedRows = communityNewsManagementDao.update(
                form.getId(),
                title,
                summary,
                category,
                sourceName,
                sourceUrl,
                form.isActive(),
                imageData,
                imageContentType,
                replaceImage);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The community news item could not be saved.");
        }

        if (form.isActive() && !existing.active()) {
            notificationService.communityNewsPublished(title, summary);
        }
    }

    private boolean matchesSearch(CommunityNewsRecord news, String query) {
        if (query.isBlank()) {
            return true;
        }

        return contains(news.title(), query)
                || contains(news.category(), query)
                || contains(news.sourceName(), query)
                || contains(news.summary(), query);
    }

    private boolean matchesVisibility(
            CommunityNewsRecord news,
            String visibility) {
        if (visibility.isBlank() || "all".equalsIgnoreCase(visibility)) {
            return true;
        }

        if ("active".equalsIgnoreCase(visibility)) {
            return news.active();
        }

        if ("hidden".equalsIgnoreCase(visibility)) {
            return !news.active();
        }

        return true;
    }

    private void validateImage(MultipartFile file) {
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException(
                    "The image must be 5 MB or smaller.");
        }

        String contentType =
                normalizedImageContentType(file.getContentType());

        if (contentType == null) {
            throw new IllegalArgumentException(
                    "Upload a PNG, JPEG, or WebP image.");
        }

        try {
            byte[] bytes = file.getBytes();

            if (!hasMatchingSignature(bytes, contentType)) {
                throw new IllegalArgumentException(
                        "The uploaded file does not appear to be a valid "
                                + contentType.substring("image/".length())
                                        .toUpperCase(Locale.ROOT)
                                + " image.");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "The uploaded image could not be read.",
                    exception);
        }
    }

    private String normalizedImageContentType(String contentType) {
        if (contentType == null) {
            return null;
        }

        String normalized = contentType.trim().toLowerCase(Locale.ROOT);

        return switch (normalized) {
            case "image/jpeg", "image/jpg" -> "image/jpeg";
            case "image/png" -> "image/png";
            case "image/webp" -> "image/webp";
            default -> null;
        };
    }

    private boolean hasMatchingSignature(
            byte[] bytes,
            String contentType) {
        if ("image/jpeg".equals(contentType)) {
            return bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
        }

        if ("image/png".equals(contentType)) {
            byte[] signature = {
                    (byte) 0x89, 0x50, 0x4E, 0x47,
                    0x0D, 0x0A, 0x1A, 0x0A
            };

            if (bytes.length < signature.length) {
                return false;
            }

            for (int i = 0; i < signature.length; i++) {
                if (bytes[i] != signature[i]) {
                    return false;
                }
            }

            return true;
        }

        if ("image/webp".equals(contentType)) {
            return bytes.length >= 12
                    && bytes[0] == 'R'
                    && bytes[1] == 'I'
                    && bytes[2] == 'F'
                    && bytes[3] == 'F'
                    && bytes[8] == 'W'
                    && bytes[9] == 'E'
                    && bytes[10] == 'B'
                    && bytes[11] == 'P';
        }

        return false;
    }

    private void validateSourceUrl(String sourceUrl) {
        try {
            URI uri = URI.create(sourceUrl);
            String scheme = uri.getScheme();

            if (uri.getHost() == null
                    || scheme == null
                    || (!"http".equalsIgnoreCase(scheme)
                    && !"https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException(
                        "Enter a valid source URL beginning with http:// or https://.");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Enter a valid source URL beginning with http:// or https://.");
        }
    }

    private String required(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(errorMessage);
        }

        return value.trim();
    }

    private String optional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query);
    }
}