package edu.bluemoon.apartments.web;

import java.time.LocalDate;
import java.util.List;

import edu.bluemoon.apartments.data.AnnouncementRecord;
import edu.bluemoon.apartments.service.AnnouncementManagementService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AnnouncementManagementController {
    private final AnnouncementManagementService announcementManagementService;

    public AnnouncementManagementController(
            AnnouncementManagementService announcementManagementService) {
        this.announcementManagementService = announcementManagementService;
    }

    @GetMapping("/admin/announcements")
    public String announcements(
            HttpSession session,
            Model model,
            @RequestParam(defaultValue = "directory") String tab,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "all") String visibility,
            @RequestParam(required = false) Long announcementId) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        String selectedTab = switch (tab.toLowerCase()) {
            case "create" -> "create";
            case "edit", "publish" -> "edit";
            default -> "directory";
        };

        List<AnnouncementRecord> announcements =
                announcementManagementService.recentAnnouncements(search, visibility);

        AnnouncementRecord selectedAnnouncement = null;
        AnnouncementForm form = new AnnouncementForm();

        if (announcementId != null) {
            try {
                selectedAnnouncement =
                        announcementManagementService.findAnnouncement(announcementId);
            } catch (IllegalArgumentException ignored) {
                // The page still loads if the announcement was removed.
            }
        } else if ("edit".equals(selectedTab) && !announcements.isEmpty()) {
            selectedAnnouncement = announcements.get(0);
        }

        if (selectedAnnouncement != null && "edit".equals(selectedTab)) {
            form = toForm(selectedAnnouncement);
        }

        // A validation failure redirects back with the user's submitted values.
        if (model.containsAttribute("announcementForm")) {
            form = (AnnouncementForm) model.getAttribute("announcementForm");
        }

        model.addAttribute("adminName", session.getAttribute("userName"));
        model.addAttribute("summary", announcementManagementService.summary());
        model.addAttribute("announcements", announcements);
        model.addAttribute("selectedAnnouncement", selectedAnnouncement);
        model.addAttribute("announcementForm", form);
        model.addAttribute("tab", selectedTab);
        model.addAttribute("search", search);
        model.addAttribute("visibility", visibility);

        return "admin-announcements";
    }

    @PostMapping("/admin/announcements/save")
    public String saveAnnouncement(
            HttpSession session,
            @ModelAttribute("announcementForm") AnnouncementForm form,
            RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        boolean creating = form.getId() == null;

        try {
            announcementManagementService.saveAnnouncement(form);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    creating
                            ? "Announcement saved successfully."
                            : "Announcement changes saved successfully.");

            return "redirect:/admin/announcements";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());
            redirectAttributes.addFlashAttribute("announcementForm", form);

            if (creating) {
                return "redirect:/admin/announcements?tab=create";
            }

            return "redirect:/admin/announcements?tab=edit&announcementId="
                    + form.getId();
        }
    }

    private AnnouncementForm toForm(AnnouncementRecord announcement) {
        AnnouncementForm form = new AnnouncementForm();
        form.setId(announcement.id());
        form.setTitle(announcement.title());
        form.setMessage(announcement.message());
        form.setCategory(announcement.category());
        form.setPriority(announcement.priority());
        form.setPublished(announcement.published());

        if (announcement.expiresAt() != null) {
            // The DAO stores expiration as the start of the following day.
            LocalDate expirationDate = announcement.expiresAt()
                    .toLocalDate()
                    .minusDays(1);
            form.setExpirationDate(expirationDate);
        }

        return form;
    }

    private boolean isAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");
        String role = String.valueOf(userRole);

        return userId instanceof Number
                && ("admin".equalsIgnoreCase(role)
                || "super_admin".equalsIgnoreCase(role));
    }
}